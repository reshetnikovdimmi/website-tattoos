package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.ChatMessage;
import ru.tattoo.maxsim.model.ChatSenderRole;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByConversation_IdAndIdGreaterThanOrderByIdAsc(Long conversationId, Long afterId);

    List<ChatMessage> findByConversation_IdOrderByIdAsc(Long conversationId);

    default List<ChatMessage> findByConversationIdAndIdGreaterThanOrderByIdAsc(Long conversationId, Long afterId) {
        return findByConversation_IdAndIdGreaterThanOrderByIdAsc(conversationId, afterId);
    }

    long countByConversation_IdAndSenderRoleAndReadByUserFalse(Long conversationId, ChatSenderRole role);

    long countByConversation_IdAndSenderRoleAndReadByAdminFalse(Long conversationId, ChatSenderRole role);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("update ChatMessage m set m.readByUser = true "
            + "where m.conversation.id = :conversationId "
            + "and m.senderRole = ru.tattoo.maxsim.model.ChatSenderRole.ADMIN "
            + "and m.readByUser = false")
    int markReadByUser(@Param("conversationId") Long conversationId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("update ChatMessage m set m.readByAdmin = true "
            + "where m.conversation.id = :conversationId "
            + "and m.senderRole = ru.tattoo.maxsim.model.ChatSenderRole.USER "
            + "and m.readByAdmin = false")
    int markReadByAdmin(@Param("conversationId") Long conversationId);
}
