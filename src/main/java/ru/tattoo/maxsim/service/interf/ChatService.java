package ru.tattoo.maxsim.service.interf;

import ru.tattoo.maxsim.model.DTO.ChatConversationSummary;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;

import java.util.List;
import java.util.Optional;

public interface ChatService {

    List<ChatMessageDto> messagesForUser(String login, long afterId);

    ChatMessageDto sendUserMessage(String login, String body);

    long unreadForUser(String login);

    List<ChatConversationSummary> listConversations();

    Optional<ChatConversationSummary> conversationForAdmin(long conversationId);

    List<ChatMessageDto> messagesForAdmin(long conversationId, long afterId);

    ChatMessageDto sendAdminMessage(long conversationId, String adminLogin, String body);

    void markReadByUser(String login);

    void markReadByAdmin(long conversationId);

    void closeConversation(long conversationId);

    void reopenConversation(long conversationId);
}
