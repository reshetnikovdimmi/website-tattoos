package ru.tattoo.maxsim.service.impl;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.ChatConversation;
import ru.tattoo.maxsim.model.ChatConversationStatus;
import ru.tattoo.maxsim.model.ChatMessage;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.UserRole;
import ru.tattoo.maxsim.model.DTO.ChatConversationSummary;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.ChatConversationRepository;
import ru.tattoo.maxsim.repository.ChatMessageRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.ChatRateLimitService;
import ru.tattoo.maxsim.service.interf.ChatService;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class ChatServiceImpl implements ChatService {

    private static final int MAX_BODY_LENGTH = 4000;
    private static final String EMPTY_MESSAGE = "Сообщение не может быть пустым";
    private static final String TOO_LONG_MESSAGE = "Сообщение слишком длинное";
    private static final String CLOSED_CONVERSATION_MESSAGE = "Диалог закрыт";
    private static final String RATE_LIMIT_MESSAGE = "Слишком много сообщений. Попробуйте позже.";

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChatRateLimitService rateLimitService;

    public ChatServiceImpl(ChatConversationRepository conversationRepository,
                           ChatMessageRepository messageRepository,
                           UserRepository userRepository,
                           ChatRateLimitService rateLimitService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.rateLimitService = rateLimitService;
    }

    @Override
    @Transactional
    public List<ChatMessageDto> messagesForUser(String login, long afterId) {
        Optional<ChatConversation> found = conversationRepository.findByUser_Login(login);
        if (found.isEmpty()) {
            return List.of();
        }
        ChatConversation conversation = found.get();
        List<ChatMessage> messages = messageRepository
                .findByConversation_IdAndIdGreaterThanOrderByIdAsc(conversation.getId(), afterId);
        List<ChatMessageDto> result = messages.stream().map(this::toDto).toList();
        messageRepository.markReadByUser(conversation.getId());
        return result;
    }

    @Override
    @Transactional
    public ChatMessageDto sendUserMessage(String login, String body) {
        String text = normalizeBody(body);
        if (!rateLimitService.tryAcquire(login)) {
            throw new ValidationException(RATE_LIMIT_MESSAGE);
        }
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
        try {
            conversationRepository.save(conversation);
        } catch (DataIntegrityViolationException ex) {
            conversation = conversationRepository.findByUser_Login(login)
                    .orElseThrow(() -> ex);
            if (conversation.getStatus() == ChatConversationStatus.CLOSED) {
                throw new ValidationException(CLOSED_CONVERSATION_MESSAGE);
            }
            conversation.setLastMessageAt(now);
        }
        ChatMessage message = new ChatMessage(null, conversation, user, ChatSenderRole.USER,
                text, true, false, now);
        messageRepository.save(message);
        return toDto(message);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadForUser(String login) {
        return conversationRepository.findByUser_Login(login)
                .map(conversation -> messageRepository.countByConversation_IdAndSenderRoleAndReadByUserFalse(
                        conversation.getId(), ChatSenderRole.ADMIN))
                .orElse(0L);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatConversationSummary> listConversations() {
        return conversationRepository.findAllByOrderByLastMessageAtDescIdDesc().stream()
                .sorted(Comparator
                        .comparing(ChatConversation::getLastMessageAt,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ChatConversation::getId,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ChatConversationSummary> conversationForAdmin(long conversationId) {
        return conversationRepository.findById(conversationId).map(this::toSummary);
    }

    @Override
    @Transactional
    public List<ChatMessageDto> messagesForAdmin(long conversationId, long afterId) {
        conversationRepository.findById(conversationId)
                .orElseThrow(() -> new EntityNotFoundException("Диалог не найден: " + conversationId));
        List<ChatMessage> messages = messageRepository
                .findByConversation_IdAndIdGreaterThanOrderByIdAsc(conversationId, afterId);
        List<ChatMessageDto> result = messages.stream().map(this::toDto).toList();
        markReadByAdmin(conversationId);
        return result;
    }

    @Override
    @Transactional
    public ChatMessageDto sendAdminMessage(long conversationId, String adminLogin, String body) {
        String text = normalizeBody(body);
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new EntityNotFoundException("Диалог не найден: " + conversationId));
        User admin = userRepository.findByLogin(adminLogin)
                .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден: " + adminLogin));
        if (!UserRole.ADMIN.name().equals(admin.getRole())) {
            throw new AccessDeniedException("Недостаточно прав для ответа от имени администратора");
        }
        LocalDateTime now = LocalDateTime.now();
        conversation.setLastMessageAt(now);
        conversationRepository.save(conversation);
        ChatMessage message = new ChatMessage(null, conversation, admin, ChatSenderRole.ADMIN,
                text, false, true, now);
        messageRepository.save(message);
        return toDto(message);
    }

    @Override
    @Transactional
    public void markReadByUser(String login) {
        conversationRepository.findByUser_Login(login)
                .ifPresent(conversation -> messageRepository.markReadByUser(conversation.getId()));
    }

    @Override
    @Transactional
    public void markReadByAdmin(long conversationId) {
        messageRepository.markReadByAdmin(conversationId);
    }

    @Override
    @Transactional
    public void closeConversation(long conversationId) {
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new EntityNotFoundException("Диалог не найден: " + conversationId));
        conversation.setStatus(ChatConversationStatus.CLOSED);
        conversationRepository.save(conversation);
    }

    @Override
    @Transactional
    public void reopenConversation(long conversationId) {
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new EntityNotFoundException("Диалог не найден: " + conversationId));
        conversation.setStatus(ChatConversationStatus.OPEN);
        conversationRepository.save(conversation);
    }

    private String normalizeBody(String body) {
        if (body == null || body.isBlank()) {
            throw new ValidationException(EMPTY_MESSAGE);
        }
        String text = body.trim();
        if (text.length() > MAX_BODY_LENGTH) {
            throw new ValidationException(TOO_LONG_MESSAGE);
        }
        return text;
    }

    private ChatMessageDto toDto(ChatMessage message) {
        return new ChatMessageDto(message.getId(), message.getBody(), message.getSenderRole(),
                message.getCreatedAt());
    }

    private ChatConversationSummary toSummary(ChatConversation conversation) {
        Long conversationId = conversation.getId();
        List<ChatMessage> messages = messageRepository.findByConversation_IdOrderByIdAsc(conversationId);
        String lastMessage = messages == null || messages.isEmpty()
                ? null
                : messages.get(messages.size() - 1).getBody();
        long unread = messageRepository.countByConversation_IdAndSenderRoleAndReadByAdminFalse(
                conversationId, ChatSenderRole.USER);
        User user = conversation.getUser();
        return new ChatConversationSummary(
                conversationId,
                user.getLogin(),
                user.getEmail(),
                lastMessage,
                conversation.getLastMessageAt(),
                unread,
                conversation.getStatus());
    }
}
