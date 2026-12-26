package ru.tattoo.maxsim.model.DTO;

import ru.tattoo.maxsim.model.ChatSenderRole;

import java.time.LocalDateTime;

public record ChatMessageDto(Long id, String body, ChatSenderRole senderRole, LocalDateTime createdAt) {
}
