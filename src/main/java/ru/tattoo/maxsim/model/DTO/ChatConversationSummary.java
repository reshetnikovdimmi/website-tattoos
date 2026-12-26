package ru.tattoo.maxsim.model.DTO;

import ru.tattoo.maxsim.model.ChatConversationStatus;

import java.time.LocalDateTime;

public record ChatConversationSummary(Long id, String userLogin, String userEmail, String lastMessage,
                                      LocalDateTime lastMessageAt, long unread, ChatConversationStatus status) {
}
