package ru.tattoo.maxsim.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import ru.tattoo.maxsim.model.ChatConversation;
import ru.tattoo.maxsim.model.ChatConversationStatus;
import ru.tattoo.maxsim.model.ChatMessage;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.User;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class ChatPersistenceTest {

    @Autowired
    ChatConversationRepository conversations;
    @Autowired
    ChatMessageRepository messages;
    @Autowired
    UserRepository users;
    @Autowired
    TestEntityManager entityManager;

    private User user(String login, String role, String email) {
        return users.save(new User(null, login, "secret", role, email, null, null, null, null, null));
    }

    private ChatConversation conversation(User user) {
        return conversations.saveAndFlush(new ChatConversation(null, user, ChatConversationStatus.OPEN, null, null, null));
    }

    @Test
    void savesConversationAndMessagesInOrder() {
        User user = users.save(new User(null, "chat-user", "secret", "USER", "chat@test.ru", null, null, null, null, null));
        ChatConversation conversation = conversations.saveAndFlush(new ChatConversation(null, user, ChatConversationStatus.OPEN, null, null, null));
        messages.saveAndFlush(new ChatMessage(null, conversation, user, ChatSenderRole.USER, "Привет", true, false, null));
        User admin = users.save(new User(null, "chat-admin", "secret", "ADMIN", "admin@test.ru", null, null, null, null, null));
        messages.saveAndFlush(new ChatMessage(null, conversation, admin, ChatSenderRole.ADMIN, "Здравствуйте", false, true, null));

        assertThat(messages.findByConversationIdAndIdGreaterThanOrderByIdAsc(conversation.getId(), 0L))
            .extracting(ChatMessage::getBody).containsExactly("Привет", "Здравствуйте");
        assertThat(conversations.findByUserId(user.getId())).isPresent();
    }

    @Test
    void supportsDeclaredRepositoryMethods() {
        User user = user("declared-user", "USER", "declared@test.ru");
        ChatConversation conversation = conversation(user);
        ChatMessage first = messages.saveAndFlush(
            new ChatMessage(null, conversation, user, ChatSenderRole.USER, "Первое", true, false, null));
        ChatMessage second = messages.saveAndFlush(
            new ChatMessage(null, conversation, user, ChatSenderRole.ADMIN, "Второе", false, true, null));

        assertThat(conversations.findByUser_Login("declared-user")).isPresent();
        assertThat(conversations.findByUser_Id(user.getId())).isPresent();
        assertThat(messages.findByConversation_IdOrderByIdAsc(conversation.getId()))
            .extracting(ChatMessage::getBody)
            .containsExactly("Первое", "Второе");
        assertThat(messages.findByConversation_IdAndIdGreaterThanOrderByIdAsc(conversation.getId(), first.getId()))
            .extracting(ChatMessage::getId)
            .containsExactly(second.getId());
    }

    @Test
    void findsConversationsOrderedByLastMessageAtThenId() {
        User first = user("order-first", "USER", "order-first@test.ru");
        User second = user("order-second", "USER", "order-second@test.ru");
        User third = user("order-third", "USER", "order-third@test.ru");
        LocalDateTime same = LocalDateTime.of(2026, 1, 1, 12, 0);

        ChatConversation older = conversations.saveAndFlush(
            new ChatConversation(null, first, ChatConversationStatus.OPEN, null, null, same.minusHours(1)));
        ChatConversation newer = conversations.saveAndFlush(
            new ChatConversation(null, second, ChatConversationStatus.OPEN, null, null, same));
        ChatConversation tied = conversations.saveAndFlush(
            new ChatConversation(null, third, ChatConversationStatus.CLOSED, null, null, same));

        assertThat(conversations.findAllByOrderByLastMessageAtDescIdDesc())
            .extracting(ChatConversation::getId)
            .containsExactly(tied.getId(), newer.getId(), older.getId());
    }

    @Test
    void countsUnreadMessagesByRoleAndMarksThemRead() {
        User user = user("reader-user", "USER", "reader@test.ru");
        User admin = user("reader-admin", "ADMIN", "reader-admin@test.ru");
        ChatConversation conversation = conversation(user);

        messages.saveAndFlush(new ChatMessage(null, conversation, user, ChatSenderRole.USER, "u-unread", true, false, null));
        messages.saveAndFlush(new ChatMessage(null, conversation, user, ChatSenderRole.USER, "u-read", true, true, null));
        messages.saveAndFlush(new ChatMessage(null, conversation, admin, ChatSenderRole.ADMIN, "a-unread-1", false, true, null));
        messages.saveAndFlush(new ChatMessage(null, conversation, admin, ChatSenderRole.ADMIN, "a-unread-2", false, true, null));
        messages.saveAndFlush(new ChatMessage(null, conversation, admin, ChatSenderRole.ADMIN, "a-read", true, true, null));
        entityManager.flush();
        entityManager.clear();

        assertThat(messages.countByConversation_IdAndSenderRoleAndReadByAdminFalse(
            conversation.getId(), ChatSenderRole.USER)).isEqualTo(1);
        assertThat(messages.countByConversation_IdAndSenderRoleAndReadByUserFalse(
            conversation.getId(), ChatSenderRole.ADMIN)).isEqualTo(2);

        int markedForUser = messages.markReadByUser(conversation.getId());
        int markedForAdmin = messages.markReadByAdmin(conversation.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(markedForUser).isEqualTo(2);
        assertThat(markedForAdmin).isEqualTo(1);

        List<ChatMessage> loaded = messages.findByConversation_IdOrderByIdAsc(conversation.getId());
        assertThat(loaded)
            .extracting(ChatMessage::getBody)
            .containsExactly("u-unread", "u-read", "a-unread-1", "a-unread-2", "a-read");
        assertThat(loaded).allMatch(message -> message.isReadByUser() && message.isReadByAdmin());

        assertThat(messages.markReadByUser(conversation.getId())).isZero();
        assertThat(messages.markReadByAdmin(conversation.getId())).isZero();
    }

    @Test
    void fillsTimestampsAndDefaultsOnPersistAndUpdate() {
        User user = user("dates-user", "USER", "dates@test.ru");

        ChatConversation conversation = conversations.saveAndFlush(
            new ChatConversation(null, user, null, null, null, null));

        assertThat(conversation.getStatus()).isEqualTo(ChatConversationStatus.OPEN);
        assertThat(conversation.getCreatedAt()).isNotNull();
        assertThat(conversation.getUpdatedAt()).isNotNull();

        LocalDateTime oldUpdatedAt = LocalDateTime.of(2020, 1, 1, 0, 0);
        conversation.setStatus(ChatConversationStatus.CLOSED);
        conversation.setUpdatedAt(oldUpdatedAt);
        conversation = conversations.saveAndFlush(conversation);
        assertThat(conversation.getUpdatedAt()).isAfter(oldUpdatedAt);

        ChatMessage message = messages.saveAndFlush(
            new ChatMessage(null, conversation, user, ChatSenderRole.USER, "Текст", true, false, null));
        assertThat(message.getCreatedAt()).isNotNull();
    }

    @Test
    void enforcesSingleConversationPerUser() {
        User user = user("unique-user", "USER", "unique@test.ru");
        conversation(user);

        assertThatThrownBy(() -> conversations.saveAndFlush(
            new ChatConversation(null, user, ChatConversationStatus.OPEN, null, null, null)))
            .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void readingMissingConversationDoesNotCreateRows() {
        User user = user("no-chat-user", "USER", "no-chat@test.ru");
        entityManager.flush();
        entityManager.clear();

        assertThat(conversations.findByUser_Id(user.getId())).isEmpty();
        assertThat(conversations.findByUser_Login("no-chat-user")).isEmpty();
        assertThat(conversations.findAllByOrderByLastMessageAtDescIdDesc()).isEmpty();
        assertThat(conversations.count()).isZero();
        assertThat(messages.count()).isZero();
    }
}
