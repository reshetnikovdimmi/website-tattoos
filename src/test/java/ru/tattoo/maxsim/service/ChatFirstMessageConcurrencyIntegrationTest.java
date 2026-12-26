package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import ru.tattoo.maxsim.model.ChatConversation;
import ru.tattoo.maxsim.model.ChatMessage;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.ChatConversationRepository;
import ru.tattoo.maxsim.repository.ChatMessageRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.interf.ChatService;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reproduces simultaneous first messages from two requests using the real
 * Spring/JPA transaction boundary (H2 test profile). A repository decorator
 * only coordinates the two initial reads so both requests observe "no
 * conversation" before either writes; all persistence and transaction work
 * still goes through the real JPA stack.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@Import(ChatFirstMessageConcurrencyIntegrationTest.CoordinatedReadConfig.class)
class ChatFirstMessageConcurrencyIntegrationTest {

    @Autowired
    private ChatService chatService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatConversationRepository conversationRepository;

    @Autowired
    private ChatMessageRepository messageRepository;

    @Autowired
    private FirstReadBarrier firstReadBarrier;

    @AfterEach
    void tearDown() {
        firstReadBarrier.disarm();
    }

    @Test
    void twoParallelFirstMessagesCreateSingleConversationAndSaveBothMessages() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String login = "race" + suffix;
        User user = userRepository.save(
                new User(null, login, "secret", "USER", login + "@test.ru", null, null, null, null, null));

        firstReadBarrier.arm(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<ChatMessageDto> first = executor.submit(sendAfter(start, login, "Первое"));
        Future<ChatMessageDto> second = executor.submit(sendAfter(start, login, "Второе"));
        start.countDown();

        try {
            ChatMessageDto firstResult = first.get(15, TimeUnit.SECONDS);
            ChatMessageDto secondResult = second.get(15, TimeUnit.SECONDS);

            assertThat(firstResult.body()).isEqualTo("Первое");
            assertThat(secondResult.body()).isEqualTo("Второе");
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
            firstReadBarrier.disarm();
        }

        ChatConversation conversation = conversationRepository.findByUser_Login(login).orElseThrow();
        List<ChatMessage> messages = messageRepository
                .findByConversation_IdOrderByIdAsc(conversation.getId());

        assertThat(conversation.getUser().getId()).isEqualTo(user.getId());
        assertThat(messages)
                .extracting(ChatMessage::getBody)
                .containsExactlyInAnyOrder("Первое", "Второе");
        assertThat(messages)
                .extracting(ChatMessage::getSenderRole)
                .containsOnly(ChatSenderRole.USER);
        assertThat(conversationRepository.findByUser_Id(user.getId())).isPresent();
    }

    private Callable<ChatMessageDto> sendAfter(java.util.concurrent.CountDownLatch start,
                                               String login, String body) {
        return () -> {
            start.await();
            return chatService.sendUserMessage(login, body);
        };
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class CoordinatedReadConfig {

        @Bean
        FirstReadBarrier firstReadBarrier() {
            return new FirstReadBarrier();
        }

        @Bean
        @Primary
        ChatConversationRepository coordinatingChatConversationRepository(
                @Qualifier("chatConversationRepository") ChatConversationRepository delegate,
                FirstReadBarrier barrier) {
            return (ChatConversationRepository) Proxy.newProxyInstance(
                    ChatConversationRepository.class.getClassLoader(),
                    new Class<?>[]{ChatConversationRepository.class},
                    (proxy, method, args) -> {
                        try {
                            Object result = method.invoke(delegate, args);
                            if ("findByUser_Login".equals(method.getName())) {
                                barrier.afterRead();
                            }
                            return result;
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        }
    }

    /**
     * Holds both concurrent requests right after their first
     * {@code findByUser_Login} read so both return an empty result before
     * either request tries to insert a conversation. Retries happen in a new
     * transaction and pass through without waiting.
     */
    static class FirstReadBarrier {

        private final AtomicInteger remaining = new AtomicInteger();
        private final CyclicBarrier barrier = new CyclicBarrier(2);

        void arm(int participants) {
            barrier.reset();
            remaining.set(participants);
        }

        void disarm() {
            remaining.set(0);
            barrier.reset();
        }

        void afterRead() {
            int before = remaining.getAndUpdate(value -> value > 0 ? value - 1 : 0);
            if (before <= 0) {
                return;
            }
            try {
                barrier.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while coordinating first-message reads", e);
            } catch (BrokenBarrierException | TimeoutException e) {
                throw new IllegalStateException("Timed out while coordinating first-message reads", e);
            }
        }
    }
}
