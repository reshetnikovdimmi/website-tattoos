package ru.tattoo.maxsim.service.impl;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.ChatConversation;
import ru.tattoo.maxsim.model.ChatConversationStatus;
import ru.tattoo.maxsim.model.ChatMessage;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.ChatConversationRepository;
import ru.tattoo.maxsim.repository.ChatMessageRepository;
import ru.tattoo.maxsim.repository.UserRepository;

import java.time.LocalDateTime;

/**
 * Persists one user chat message (creating the conversation on first use)
 * inside its own transaction. {@link ChatServiceImpl} catches a unique
 * constraint race on the first message and retries by invoking this bean
 * again, so the failed transaction has already been rolled back and the retry
 * reads the committed conversation from a fresh transaction.
 */
@Service
public class ChatUserMessageWriter {

    private static final String CLOSED_CONVERSATION_MESSAGE = "Диалог закрыт";

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;

    public ChatUserMessageWriter(ChatConversationRepository conversationRepository,
                                 ChatMessageRepository messageRepository,
                                 UserRepository userRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ChatMessage writeUserMessage(String login, String text) {
        User user = userRepository.findByLogin(login)
                .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден: " + login));
        LocalDateTime now = LocalDateTime.now();
        ChatConversation conversation = conversationRepository.findByUser_Login(login).orElse(null);
        if (conversation == null) {
            conversation = new ChatConversation(null, user, ChatConversationStatus.OPEN, now, now, now);
        }
        if (conversation.getStatus() == ChatConversationStatus.CLOSED) {
            throw new ValidationException(CLOSED_CONVERSATION_MESSAGE);
        }
        conversation.setLastMessageAt(now);
        conversationRepository.save(conversation);
        ChatMessage message = new ChatMessage(null, conversation, user, ChatSenderRole.USER,
                text, true, false, now);
        messageRepository.save(message);
        return message;
    }
}
