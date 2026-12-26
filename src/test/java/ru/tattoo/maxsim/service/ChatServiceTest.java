package ru.tattoo.maxsim.service;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.ChatConversation;
import ru.tattoo.maxsim.model.ChatConversationStatus;
import ru.tattoo.maxsim.model.ChatMessage;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.DTO.ChatConversationSummary;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.ChatConversationRepository;
import ru.tattoo.maxsim.repository.ChatMessageRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.impl.ChatServiceImpl;
import ru.tattoo.maxsim.service.impl.ChatUserMessageWriter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatConversationRepository conversationRepository;
    @Mock
    private ChatMessageRepository messageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ChatRateLimitService rateLimitService;

    private ChatServiceImpl service() {
        ChatUserMessageWriter writer = new ChatUserMessageWriter(
                conversationRepository, messageRepository, userRepository);
        return new ChatServiceImpl(
                conversationRepository, messageRepository, userRepository, rateLimitService, writer);
    }

    @Test
    void firstUserMessageCreatesOpenConversation() {
        User client = user(1L, "client", "USER", "client@test.ru");
        when(rateLimitService.tryAcquire("client")).thenReturn(true);
        when(userRepository.findByLogin("client")).thenReturn(Optional.of(client));
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.empty());
        ArgumentCaptor<ChatConversation> conversationCaptor = ArgumentCaptor.forClass(ChatConversation.class);
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);

        ChatMessageDto result = service().sendUserMessage("client", "Привет");

        assertThat(result.body()).isEqualTo("Привет");
        assertThat(result.senderRole()).isEqualTo(ChatSenderRole.USER);
        assertThat(result.createdAt()).isNotNull();
        verify(conversationRepository).save(conversationCaptor.capture());
        ChatConversation savedConversation = conversationCaptor.getValue();
        assertThat(savedConversation.getStatus()).isEqualTo(ChatConversationStatus.OPEN);
        assertThat(savedConversation.getUser()).isSameAs(client);
        assertThat(savedConversation.getLastMessageAt()).isNotNull();
        verify(messageRepository).save(messageCaptor.capture());
        ChatMessage savedMessage = messageCaptor.getValue();
        assertThat(savedMessage.getBody()).isEqualTo("Привет");
        assertThat(savedMessage.getSender()).isSameAs(client);
        assertThat(savedMessage.getSenderRole()).isEqualTo(ChatSenderRole.USER);
        assertThat(savedMessage.getConversation()).isSameAs(savedConversation);
        assertThat(savedMessage.isReadByUser()).isTrue();
        assertThat(savedMessage.isReadByAdmin()).isFalse();
        assertThat(savedMessage.getCreatedAt()).isNotNull();
    }

    @Test
    void existingOpenConversationGetsNewMessageAndUpdatedLastMessageAt() {
        User client = user(1L, "client", "USER", "client@test.ru");
        LocalDateTime previous = LocalDateTime.now().minusHours(1);
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, previous);
        when(rateLimitService.tryAcquire("client")).thenReturn(true);
        when(userRepository.findByLogin("client")).thenReturn(Optional.of(client));
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.of(conversation));

        ChatMessageDto result = service().sendUserMessage("client", "Ещё одно");

        assertThat(result.body()).isEqualTo("Ещё одно");
        assertThat(conversation.getLastMessageAt()).isAfter(previous);
        verify(conversationRepository).save(conversation);
        verify(messageRepository).save(any(ChatMessage.class));
    }

    @Test
    void userMessageIsTrimmedBeforeSaving() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        when(rateLimitService.tryAcquire("client")).thenReturn(true);
        when(userRepository.findByLogin("client")).thenReturn(Optional.of(client));
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.of(conversation));

        ChatMessageDto result = service().sendUserMessage("client", "  Привет  ");

        assertThat(result.body()).isEqualTo("Привет");
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(messageRepository).save(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getBody()).isEqualTo("Привет");
    }

    @Test
    void blankMessageIsRejected() {
        assertThatThrownBy(() -> service().sendUserMessage("client", null))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Сообщение не может быть пустым");
        assertThatThrownBy(() -> service().sendUserMessage("client", "   "))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Сообщение не может быть пустым");
        verifyNoInteractions(conversationRepository, messageRepository, userRepository, rateLimitService);
    }

    @Test
    void tooLongMessageIsRejected() {
        assertThatThrownBy(() -> service().sendUserMessage("client", "a".repeat(4001)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Сообщение слишком длинное");
        verifyNoInteractions(conversationRepository, messageRepository, userRepository, rateLimitService);
    }

    @Test
    void messageOfExactlyMaximumLengthIsAccepted() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        when(rateLimitService.tryAcquire("client")).thenReturn(true);
        when(userRepository.findByLogin("client")).thenReturn(Optional.of(client));
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.of(conversation));
        String body = "a".repeat(4000);

        ChatMessageDto result = service().sendUserMessage("client", body);

        assertThat(result.body()).hasSize(4000);
        verify(messageRepository).save(any(ChatMessage.class));
    }

    @Test
    void closedConversationRejectsUserMessage() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.CLOSED, null);
        when(rateLimitService.tryAcquire("client")).thenReturn(true);
        when(userRepository.findByLogin("client")).thenReturn(Optional.of(client));
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.of(conversation));

        assertThatThrownBy(() -> service().sendUserMessage("client", "Привет"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Диалог закрыт");
        verify(conversationRepository, never()).save(any());
        verify(messageRepository, never()).save(any());
    }

    @Test
    void unknownUserIsRejectedWhenSendingMessage() {
        when(rateLimitService.tryAcquire("ghost")).thenReturn(true);
        when(userRepository.findByLogin("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().sendUserMessage("ghost", "Привет"))
                .isInstanceOf(EntityNotFoundException.class);
        verify(conversationRepository, never()).save(any());
        verify(messageRepository, never()).save(any());
    }

    @Test
    void rateLimitRejectsTooManyMessages() {
        when(rateLimitService.tryAcquire("client")).thenReturn(false);

        assertThatThrownBy(() -> service().sendUserMessage("client", "Привет"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Слишком много сообщений. Попробуйте позже.");
        verifyNoInteractions(conversationRepository, messageRepository, userRepository);
    }

    @Test
    void firstConversationRaceIsRetriedByReadingExistingConversation() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation existing = conversation(9L, client, ChatConversationStatus.OPEN, null);
        when(rateLimitService.tryAcquire("client")).thenReturn(true);
        when(userRepository.findByLogin("client")).thenReturn(Optional.of(client));
        when(conversationRepository.findByUser_Login("client"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));
        when(conversationRepository.save(any(ChatConversation.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate user_id"))
                .thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);

        ChatMessageDto result = service().sendUserMessage("client", "Привет");

        assertThat(result.body()).isEqualTo("Привет");
        verify(conversationRepository, times(2)).findByUser_Login("client");
        verify(conversationRepository, times(2)).save(any(ChatConversation.class));
        verify(messageRepository).save(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getConversation()).isSameAs(existing);
    }

    @Test
    void adminReplyMarksMessageUnreadForUser() {
        User client = user(1L, "client", "USER", "client@test.ru");
        User admin = user(2L, "admin", "ADMIN", "admin@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        when(conversationRepository.findById(5L)).thenReturn(Optional.of(conversation));
        when(userRepository.findByLogin("admin")).thenReturn(Optional.of(admin));
        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);

        ChatMessageDto result = service().sendAdminMessage(5L, "admin", "  Здравствуйте  ");

        assertThat(result.body()).isEqualTo("Здравствуйте");
        assertThat(result.senderRole()).isEqualTo(ChatSenderRole.ADMIN);
        verify(messageRepository).save(messageCaptor.capture());
        ChatMessage message = messageCaptor.getValue();
        assertThat(message.isReadByUser()).isFalse();
        assertThat(message.isReadByAdmin()).isTrue();
        assertThat(message.getSender()).isSameAs(admin);
        assertThat(message.getSenderRole()).isEqualTo(ChatSenderRole.ADMIN);
        assertThat(message.getConversation()).isSameAs(conversation);
        assertThat(message.getBody()).isEqualTo("Здравствуйте");
        assertThat(message.getCreatedAt()).isNotNull();
        assertThat(conversation.getLastMessageAt()).isNotNull();
        verify(conversationRepository).save(conversation);
    }

    @Test
    void adminMessageForMissingConversationThrowsEntityNotFound() {
        when(conversationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().sendAdminMessage(99L, "admin", "Привет"))
                .isInstanceOf(EntityNotFoundException.class);
        verify(messageRepository, never()).save(any());
    }

    @Test
    void nonAdminCannotSendAdminMessage() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        when(conversationRepository.findById(5L)).thenReturn(Optional.of(conversation));
        when(userRepository.findByLogin("client")).thenReturn(Optional.of(client));

        assertThatThrownBy(() -> service().sendAdminMessage(5L, "client", "Привет"))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(messageRepository, never()).save(any());
    }

    @Test
    void adminMessageRejectsBlankBody() {
        assertThatThrownBy(() -> service().sendAdminMessage(5L, "admin", "  "))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Сообщение не может быть пустым");
        verifyNoInteractions(conversationRepository, messageRepository, userRepository);
    }

    @Test
    void messagesForUserReturnsMessagesAfterIdAndMarksAdminMessagesRead() {
        User client = user(1L, "client", "USER", "client@test.ru");
        User admin = user(2L, "admin", "ADMIN", "admin@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 24, 12, 0);
        ChatMessage adminMessage = message(11L, conversation, admin, ChatSenderRole.ADMIN, "Ответ", false, true, createdAt);
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.of(conversation));
        when(messageRepository.findByConversation_IdAndIdGreaterThanOrderByIdAsc(5L, 10L))
                .thenReturn(List.of(adminMessage));

        List<ChatMessageDto> result = service().messagesForUser("client", 10L);

        assertThat(result).containsExactly(new ChatMessageDto(11L, "Ответ", ChatSenderRole.ADMIN, createdAt));
        verify(messageRepository).markReadByUser(5L);
    }

    @Test
    void messagesForUserWithoutConversationReturnsEmptyAndCreatesNothing() {
        when(conversationRepository.findByUser_Login("guest")).thenReturn(Optional.empty());

        List<ChatMessageDto> result = service().messagesForUser("guest", 0L);

        assertThat(result).isEmpty();
        verify(conversationRepository, never()).save(any());
        verifyNoInteractions(messageRepository);
    }

    @Test
    void unreadForUserCountsUnreadAdminMessages() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.of(conversation));
        when(messageRepository.countByConversation_IdAndSenderRoleAndReadByUserFalse(5L, ChatSenderRole.ADMIN))
                .thenReturn(2L);

        assertThat(service().unreadForUser("client")).isEqualTo(2L);
    }

    @Test
    void unreadForUserWithoutConversationIsZero() {
        when(conversationRepository.findByUser_Login("guest")).thenReturn(Optional.empty());

        assertThat(service().unreadForUser("guest")).isZero();
        verifyNoInteractions(messageRepository);
    }

    @Test
    void listConversationsSortsByLastMessageAtDescNullsLastAndCountsUnread() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 24, 15, 0);
        User first = user(1L, "first", "USER", "first@test.ru");
        User second = user(2L, "second", "USER", "second@test.ru");
        User third = user(3L, "third", "USER", "third@test.ru");
        ChatConversation older = conversation(1L, first, ChatConversationStatus.OPEN, now.minusHours(2));
        ChatConversation newer = conversation(2L, second, ChatConversationStatus.CLOSED, now);
        ChatConversation withoutMessages = conversation(3L, third, ChatConversationStatus.OPEN, null);
        when(conversationRepository.findAllByOrderByLastMessageAtDescIdDesc())
                .thenReturn(List.of(older, withoutMessages, newer));
        when(messageRepository.findByConversation_IdOrderByIdAsc(1L)).thenReturn(List.of(
                message(10L, older, first, ChatSenderRole.USER, "Старое", true, true, now.minusHours(3)),
                message(11L, older, first, ChatSenderRole.USER, "Последнее в старом", true, false, now.minusHours(2))));
        when(messageRepository.findByConversation_IdOrderByIdAsc(2L)).thenReturn(List.of(
                message(12L, newer, second, ChatSenderRole.USER, "Новое", true, true, now)));
        when(messageRepository.findByConversation_IdOrderByIdAsc(3L)).thenReturn(List.of());
        when(messageRepository.countByConversation_IdAndSenderRoleAndReadByAdminFalse(1L, ChatSenderRole.USER))
                .thenReturn(1L);
        when(messageRepository.countByConversation_IdAndSenderRoleAndReadByAdminFalse(2L, ChatSenderRole.USER))
                .thenReturn(0L);
        when(messageRepository.countByConversation_IdAndSenderRoleAndReadByAdminFalse(3L, ChatSenderRole.USER))
                .thenReturn(0L);

        List<ChatConversationSummary> result = service().listConversations();

        assertThat(result).extracting(ChatConversationSummary::id).containsExactly(2L, 1L, 3L);
        assertThat(result.get(0)).isEqualTo(new ChatConversationSummary(
                2L, "second", "second@test.ru", "Новое", now, 0L, ChatConversationStatus.CLOSED));
        assertThat(result.get(1)).isEqualTo(new ChatConversationSummary(
                1L, "first", "first@test.ru", "Последнее в старом", now.minusHours(2), 1L, ChatConversationStatus.OPEN));
        assertThat(result.get(2).lastMessage()).isNull();
        assertThat(result.get(2).lastMessageAt()).isNull();
        assertThat(result.get(2).unread()).isZero();
    }

    @Test
    void conversationForAdminReturnsSummary() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 24, 15, 0);
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, now);
        when(conversationRepository.findById(5L)).thenReturn(Optional.of(conversation));
        when(messageRepository.findByConversation_IdOrderByIdAsc(5L)).thenReturn(List.of(
                message(11L, conversation, client, ChatSenderRole.USER, "Последнее", true, false, now)));
        when(messageRepository.countByConversation_IdAndSenderRoleAndReadByAdminFalse(5L, ChatSenderRole.USER))
                .thenReturn(1L);

        Optional<ChatConversationSummary> result = service().conversationForAdmin(5L);

        assertThat(result).contains(new ChatConversationSummary(
                5L, "client", "client@test.ru", "Последнее", now, 1L, ChatConversationStatus.OPEN));
    }

    @Test
    void conversationForAdminIsEmptyWhenMissing() {
        when(conversationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(service().conversationForAdmin(99L)).isEmpty();
        verifyNoInteractions(messageRepository);
    }

    @Test
    void messagesForAdminReturnsMessagesAndMarksUserMessagesRead() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 24, 12, 0);
        ChatMessage userMessage = message(11L, conversation, client, ChatSenderRole.USER, "Вопрос", true, false, createdAt);
        when(conversationRepository.findById(5L)).thenReturn(Optional.of(conversation));
        when(messageRepository.findByConversation_IdAndIdGreaterThanOrderByIdAsc(5L, 3L))
                .thenReturn(List.of(userMessage));

        List<ChatMessageDto> result = service().messagesForAdmin(5L, 3L);

        assertThat(result).containsExactly(new ChatMessageDto(11L, "Вопрос", ChatSenderRole.USER, createdAt));
        verify(messageRepository).markReadByAdmin(5L);
    }

    @Test
    void messagesForAdminForMissingConversationThrowsEntityNotFound() {
        when(conversationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().messagesForAdmin(99L, 0L))
                .isInstanceOf(EntityNotFoundException.class);
        verifyNoInteractions(messageRepository);
    }

    @Test
    void markReadByUserMarksAdminMessagesOfOwnConversation() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        when(conversationRepository.findByUser_Login("client")).thenReturn(Optional.of(conversation));

        service().markReadByUser("client");

        verify(messageRepository).markReadByUser(5L);
    }

    @Test
    void markReadByUserDoesNothingWithoutConversation() {
        when(conversationRepository.findByUser_Login("guest")).thenReturn(Optional.empty());

        service().markReadByUser("guest");

        verifyNoInteractions(messageRepository);
    }

    @Test
    void markReadByAdminMarksUserMessages() {
        service().markReadByAdmin(5L);

        verify(messageRepository).markReadByAdmin(5L);
    }

    @Test
    void closeConversationChangesStatusAndSaves() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.OPEN, null);
        when(conversationRepository.findById(5L)).thenReturn(Optional.of(conversation));

        service().closeConversation(5L);

        assertThat(conversation.getStatus()).isEqualTo(ChatConversationStatus.CLOSED);
        verify(conversationRepository).save(conversation);
    }

    @Test
    void reopenConversationChangesStatusAndSaves() {
        User client = user(1L, "client", "USER", "client@test.ru");
        ChatConversation conversation = conversation(5L, client, ChatConversationStatus.CLOSED, null);
        when(conversationRepository.findById(5L)).thenReturn(Optional.of(conversation));

        service().reopenConversation(5L);

        assertThat(conversation.getStatus()).isEqualTo(ChatConversationStatus.OPEN);
        verify(conversationRepository).save(conversation);
    }

    @Test
    void closeAndReopenMissingConversationThrowEntityNotFound() {
        when(conversationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().closeConversation(99L))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> service().reopenConversation(99L))
                .isInstanceOf(EntityNotFoundException.class);
        verify(conversationRepository, never()).save(any());
    }

    @Test
    void chatRateLimitAllowsTwentyMessagesPerTenMinutesPerUser() {
        ChatRateLimitService limiter = new ChatRateLimitService();

        for (int i = 1; i <= 20; i++) {
            assertThat(limiter.tryAcquire("client")).as("message %s", i).isTrue();
        }

        assertThat(limiter.tryAcquire("client")).isFalse();
        assertThat(limiter.tryAcquire("other-user")).isTrue();
    }

    private static User user(Long id, String login, String role, String email) {
        User user = new User();
        user.setId(id);
        user.setLogin(login);
        user.setRole(role);
        user.setEmail(email);
        return user;
    }

    private static ChatConversation conversation(Long id, User user, ChatConversationStatus status,
                                                 LocalDateTime lastMessageAt) {
        ChatConversation conversation = new ChatConversation();
        conversation.setId(id);
        conversation.setUser(user);
        conversation.setStatus(status);
        conversation.setLastMessageAt(lastMessageAt);
        return conversation;
    }

    private static ChatMessage message(Long id, ChatConversation conversation, User sender, ChatSenderRole role,
                                       String body, boolean readByUser, boolean readByAdmin, LocalDateTime createdAt) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setConversation(conversation);
        message.setSender(sender);
        message.setSenderRole(role);
        message.setBody(body);
        message.setReadByUser(readByUser);
        message.setReadByAdmin(readByAdmin);
        message.setCreatedAt(createdAt);
        return message;
    }
}
