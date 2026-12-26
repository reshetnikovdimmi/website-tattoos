package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.tattoo.maxsim.model.ChatConversation;

import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {

    Optional<ChatConversation> findByUser_Login(String login);

    Optional<ChatConversation> findByUser_Id(Long userId);

    default Optional<ChatConversation> findByUserId(Long userId) {
        return findByUser_Id(userId);
    }

    List<ChatConversation> findAllByOrderByLastMessageAtDescIdDesc();
}
