# Internal Chat Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use subagent-driven-development (recommended) or executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Добавить авторизованный внутренний чат клиента с администратором: история в MySQL, `/chat`, `/admin/chat`, polling новых сообщений и непрочитанные.

**Architecture:** Две таблицы (`chat_conversation`, `chat_message`) и слой `ChatService` с проверкой владельца. Пользовательский и админский контроллеры работают через PRG-формы, а обновление ленты — через JSON-endpoint и `fetch` с `textContent`. Никаких WebSocket и внешних сервисов в первой версии.

**Tech Stack:** Java 17, Spring Boot 3.4.1, Spring MVC, Spring Data JPA, Spring Security, Thymeleaf, Liquibase, MySQL 8, H2 (`application-test.properties`), Maven Wrapper.

**Spec:** `docs/superpowers/specs/2026-12-24-internal-chat.md`

## Global Constraints

- Java 17, Spring Boot 3.4.1; запускать Maven через `./mvnw`.
- Новые таблицы — только Liquibase-миграцией в `src/main/resources/db/changelog/changeset/`; файл включить в `db.changelog-master.yaml` в конец.
- Текстовые поля: `@Lob` + `@Column(name = "...", columnDefinition = "LONGTEXT")` (стандарт проекта после фикса Hibernate DDL).
- GET-запросы не создают записи в БД; диалог создаётся только при первом `POST /chat/messages`.
- В шаблонах запрещены inline `style` и `onclick`; действия — через `data-action` и `actions.js`, скрытие — через `.is-hidden`.
- После изменения CSS/JS поднимать версию в `main.css`/`fragments/scripts.html` и шаблонах.
- Проверка каждой задачи: `./mvnw -q -Dtest=<TestClass> test`; финальная: `./mvnw -q test`.
- Не делать `git push` без явного разрешения пользователя.
- Тексты UI и ошибок — на русском.

## Review Focus

- Чужой пользователь открывает `/admin/chat/{id}` или `/chat/...` с чужим `conversationId` — доступ должен быть запрещён, данные не утекают.
- В сообщении отправлен `<script>alert(1)</script>` — должен отображаться как текст, не исполняться.
- Два первых сообщения от одного пользователя одновременно — не должно быть двух диалогов; unique `user_id` + обработка `DataIntegrityViolationException` / повторное чтение.
- Закрытый диалог: пользователь не может отправить сообщение, администратор может открыть снова и ответить.
- Одновременный polling и отправка не должны дублировать сообщения в ленте (дедупликация по `id` в JS).

---

### Task 1: Схема БД, сущности и репозитории

**Files:**
- Create: `src/main/resources/db/changelog/changeset/create-chat-tables.yaml`
- Modify: `src/main/resources/db/changelog/db.changelog-master.yaml` (include новой миграции в конец)
- Create: `src/main/java/ru/tattoo/maxsim/model/ChatConversation.java`
- Create: `src/main/java/ru/tattoo/maxsim/model/ChatMessage.java`
- Create: `src/main/java/ru/tattoo/maxsim/model/ChatSenderRole.java`
- Create: `src/main/java/ru/tattoo/maxsim/model/ChatConversationStatus.java`
- Create: `src/main/java/ru/tattoo/maxsim/repository/ChatConversationRepository.java`
- Create: `src/main/java/ru/tattoo/maxsim/repository/ChatMessageRepository.java`
- Test: `src/test/java/ru/tattoo/maxsim/repository/ChatPersistenceTest.java`

**Interfaces:**
- Consumes: существующие `User`, `UserRepository`; стиль миграций из `create-about-page-table.yaml` и `create-videos-table.yaml`.
- Produces:
  - `ChatConversation`: `Long id`, `User user` (`@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false, unique = true)`), `ChatConversationStatus status`, `LocalDateTime createdAt`, `LocalDateTime updatedAt`, `LocalDateTime lastMessageAt`.
  - `ChatMessage`: `Long id`, `ChatConversation conversation`, `User sender`, `ChatSenderRole senderRole`, `String body` (`LONGTEXT`), `boolean readByUser`, `boolean readByAdmin`, `LocalDateTime createdAt`.
  - `ChatConversationRepository extends JpaRepository<ChatConversation, Long>`:
    `Optional<ChatConversation> findByUser_Login(String login)`, `Optional<ChatConversation> findByUser_Id(Long userId)`, `List<ChatConversation> findAllByOrderByLastMessageAtDescIdDesc()`.
  - `ChatMessageRepository extends JpaRepository<ChatMessage, Long>`:
    `List<ChatMessage> findByConversation_IdAndIdGreaterThanOrderByIdAsc(Long conversationId, Long afterId)`,
    `List<ChatMessage> findByConversation_IdOrderByIdAsc(Long conversationId)`,
    `long countByConversation_IdAndSenderRoleAndReadByUserFalse(Long conversationId, ChatSenderRole role)`,
    `long countByConversation_IdAndSenderRoleAndReadByAdminFalse(Long conversationId, ChatSenderRole role)`,
    `@Modifying @Query("update ChatMessage m set m.readByUser = true where m.conversation.id = :conversationId and m.senderRole = 'ADMIN' and m.readByUser = false") int markReadByUser(@Param("conversationId") Long conversationId)`,
    `@Modifying @Query("update ChatMessage m set m.readByAdmin = true where m.conversation.id = :conversationId and m.senderRole = 'USER' and m.readByAdmin = false") int markReadByAdmin(@Param("conversationId") Long conversationId)`.

- [ ] **Step 1: Написать падающий тест персистентности**

```java
@DataJpaTest
@ActiveProfiles("test")
class ChatPersistenceTest {
    @Autowired ChatConversationRepository conversations;
    @Autowired ChatMessageRepository messages;
    @Autowired UserRepository users;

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
}
```

- [ ] **Step 2: Запустить тест и убедиться, что он падает из-за отсутствующих классов**

Run: `./mvnw -q -Dtest=ChatPersistenceTest test`  
Expected: FAIL / compilation error, `ChatConversation` not found.

- [ ] **Step 3: Создать миграцию и сущности/репозитории**

`create-chat-tables.yaml`:

- `chat_conversation`: `id` bigint autoIncrement PK; `user_id` bigint not null unique; `status` varchar(20) not null default `OPEN`; `created_at`/`updated_at`/`last_message_at` timestamp; FK `fk_chat_conversation_user` на `user(id)`; unique constraint `uk_chat_conversation_user`.
- `chat_message`: `id` bigint autoIncrement PK; `conversation_id` bigint not null; `sender_id` bigint not null; `sender_role` varchar(10) not null; `body` longtext not null; `read_by_user` boolean default false not null; `read_by_admin` boolean default false not null; `created_at` timestamp; FK на `chat_conversation(id)` и `user(id)`; индексы `(conversation_id, id)` и `(conversation_id, created_at)`.
- Сущности с `@PrePersist`/`@PreUpdate` для дат; `@Enumerated(EnumType.STRING)` для enum.

- [ ] **Step 4: Запустить тест**

Run: `./mvnw -q -Dtest=ChatPersistenceTest test`  
Expected: PASS.

- [ ] **Step 5: Проверить миграцию на MySQL**

Запустить `./mvnw -q spring-boot:run -Dspring-boot.run.profiles=local` и убедиться в логе, что `create-chat-tables` выполнена; проверить `SHOW TABLES` и отсутствие ошибок Hibernate. Остановить процесс.

- [ ] **Step 6: Commit**

```bash
git add src/main/resources/db/changelog src/main/java/ru/tattoo/maxsim/model/Chat*.java src/main/java/ru/tattoo/maxsim/repository/Chat*.java src/test/java/ru/tattoo/maxsim/repository/ChatPersistenceTest.java
git commit -m "feat(chat): add chat schema, entities and repositories"
```

---

### Task 2: Сервис чата, права доступа и антиспам

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/model/DTO/ChatMessageDto.java`
- Create: `src/main/java/ru/tattoo/maxsim/model/DTO/ChatConversationSummary.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/interf/ChatService.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/impl/ChatServiceImpl.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/ChatRateLimitService.java`
- Test: `src/test/java/ru/tattoo/maxsim/service/ChatServiceTest.java`

**Interfaces:**
- Consumes: репозитории и сущности Task 1; `UserRepository.findByLogin(String)`; `ValidationException`, `AccessDeniedException`, `EntityNotFoundException`.
- Produces:
  - `record ChatMessageDto(Long id, String body, ChatSenderRole senderRole, LocalDateTime createdAt)`.
  - `record ChatConversationSummary(Long id, String userLogin, String userEmail, String lastMessage, LocalDateTime lastMessageAt, long unread, ChatConversationStatus status)`.
  - `ChatService`:
    - `List<ChatMessageDto> messagesForUser(String login, long afterId)`
    - `ChatMessageDto sendUserMessage(String login, String body)`
    - `long unreadForUser(String login)`
    - `List<ChatConversationSummary> listConversations()`
    - `Optional<ChatConversationSummary> conversationForAdmin(long conversationId)`
    - `List<ChatMessageDto> messagesForAdmin(long conversationId, long afterId)`
    - `ChatMessageDto sendAdminMessage(long conversationId, String adminLogin, String body)`
    - `void markReadByUser(String login)`
    - `void markReadByAdmin(long conversationId)`
    - `void closeConversation(long conversationId)`
    - `void reopenConversation(long conversationId)`
  - `ChatRateLimitService.tryAcquire(String key)` — 20 сообщений / 10 минут.
- Rules:
  - `normalizeBody`: `body == null || body.isBlank()` → `ValidationException("Сообщение не может быть пустым")`; длина > 4000 → `ValidationException("Сообщение слишком длинное")`.
  - `sendUserMessage`: найти/создать диалог пользователя; если `CLOSED` — `ValidationException("Диалог закрыт")`; `readByUser=true`, `readByAdmin=false`; обновить `lastMessageAt`; `conversationRepository.save`; ловить `DataIntegrityViolationException` при гонке и повторно читать диалог.
  - `sendAdminMessage`: диалог по id или `EntityNotFoundException`; автор — admin user; `readByAdmin=true`, `readByUser=false`.
  - `messagesForUser`: если диалога нет — `List.of()`; вернуть сообщения `id > afterId` asc; пометить админские сообщения прочитанными (`markReadByUser`).
  - `messagesForAdmin`: `conversationRepository.findById`; сообщения; `markReadByAdmin`.
  - `unreadForUser`: количество сообщений `senderRole=ADMIN`, `readByUser=false` в диалоге пользователя.
  - `listConversations`: сортировка по `lastMessageAt desc`, null — в конец; unread — count сообщений `USER` с `readByAdmin=false`.
  - `closeConversation` / `reopenConversation`: менять status и сохранять.
  - `ChatRateLimitService`: `ConcurrentHashMap<String, Deque<Instant>>`, лимит 20 за 10 минут, ключ — login пользователя.

- [ ] **Step 1: Написать падающие тесты сервиса**

```java
class ChatServiceTest {
    // mocks: ChatConversationRepository, ChatMessageRepository, UserRepository, ChatRateLimitService
    @Test void firstUserMessageCreatesOpenConversation() { ... assertThat(result.body()).isEqualTo("Привет"); verify(conversations).save(any()); }
    @Test void blankOrTooLongMessageIsRejected() { assertThatThrownBy(() -> service.sendUserMessage("client", "   ")).isInstanceOf(ValidationException.class); }
    @Test void userCannotReadAnotherConversation() { /* сервис не принимает conversationId от пользователя; проверка чужого доступа — ChatSecurityTest */ }
    @Test void closedConversationRejectsUserMessage() { ... }
    @Test void adminReplyMarksMessageUnreadForUser() { ... assertThat(message.isReadByUser()).isFalse(); }
    @Test void rateLimitRejectsTooManyMessages() { ... }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=ChatServiceTest test`  
Expected: FAIL / compilation error.

- [ ] **Step 3: Реализовать DTO, сервис и rate limit**

Следовать правилам выше; `@Transactional` на методы записи и чтения с обновлением флагов; проверка прав — в сервисе. Для `messagesForAdmin` не добавлять пользователя в модель — только DTO.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=ChatServiceTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/model/DTO/Chat*.java src/main/java/ru/tattoo/maxsim/service/Chat*.java src/main/java/ru/tattoo/maxsim/service/interf/ChatService.java src/test/java/ru/tattoo/maxsim/service/ChatServiceTest.java
git commit -m "feat(chat): add chat service, access control and rate limit"
```

---

### Task 3: Пользовательская страница `/chat` и polling

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/controller/client/ChatController.java`
- Create: `src/main/resources/templates/chat.html`
- Create: `src/main/resources/static/css/pages/chat.css`
- Create: `src/main/resources/static/js/modules/chat.js`
- Modify: `src/main/resources/static/css/main.css` (import `pages/chat.css?v=1`)
- Modify: `src/main/resources/templates/fragments/scripts.html` (подключить `modules/chat.js?v=1` только при необходимости или на всех страницах; предпочтительно на `/chat`)
- Modify: `src/main/resources/templates/fragments/header/nav.html` (пункт «Чат» для авторизованных)
- Modify: `src/main/resources/templates/fragments/footer/footer.html` (ссылка «Чат» в нижней полосе для авторизованных)
- Modify: `src/main/resources/templates/lk.html` (кнопка «Чат» в `profile-actions`)
- Test: `src/test/java/ru/tattoo/maxsim/controller/client/ChatControllerTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/templates/ChatTemplateTest.java`

**Interfaces:**
- Consumes: `ChatService` Task 2; `GlobalController` уже добавляет `seo`, `setting`, `contactInfo`; `Principal`.
- Produces:
  - `ChatController`:
    - `@GetMapping("/chat") String page(Model model, Principal principal)` → `chat`; model `chatMessages` (`messagesForUser(login, 0)`), `unread`.
    - `@PostMapping("/chat/messages") String send(@RequestParam String body, Principal principal, RedirectAttributes redirect)` → `sendUserMessage(login, body)`, `redirect:/chat`.
    - `@GetMapping("/chat/messages") @ResponseBody List<ChatMessageDto> messages(@RequestParam(defaultValue = "0") long afterId, Principal principal)`.
    - `@GetMapping("/chat/unread") @ResponseBody Map<String, Long> unread(Principal principal)` → `Map.of("unread", service.unreadForUser(login))`.
  - `/chat` page: форма `th:action="@{/chat/messages}" method="post"`, textarea `name="body" maxlength="4000" required`, пустое состояние при отсутствии сообщений.
  - `chat.js`: `poll()` каждые 5 секунд вызывает `/chat/messages?afterId=<maxId>`, добавляет сообщения через `document.createElement` и `textContent`; хранит `Set` id; при отправке формы ничего не перехватывает (обычный POST).
  - Ссылки на `/chat` — только `sec:authorize="isAuthenticated()"`.

- [ ] **Step 1: Написать падающие controller/template тесты**

```java
@WebMvcTest(ChatController.class) // с mock ChatService, SiteChromeService, GlobalController-зависимостями
class ChatControllerTest {
    @Test void unauthenticatedUserIsRedirectedToLogin() throws Exception { mockMvc.perform(get("/chat")).andExpect(redirectedUrlPattern("**/login")); }
    @Test void authenticatedUserSeesOwnMessages() throws Exception { ... with(user("client").authorities(new SimpleGrantedAuthority("USER"))) ... andExpect(view().name("chat")); }
    @Test void postTrimsMessageAndRedirects() throws Exception { ... post("/chat/messages").param("body", "  Привет  ") ... andExpect(redirectedUrl("/chat")); }
    @Test void messagesEndpointReturnsJson() throws Exception { ... get("/chat/messages?afterId=3") ... jsonPath("$[0].body").value("Ответ"); }
}
class ChatTemplateTest {
    @Test void emptyChatShowsFormAndEmptyState() { assertThat(html).contains("Напишите сообщение", "name=\"body\""); }
    @Test void messageIsEscapedAsText() { Map.of("chatMessages", List.of(new ChatMessageDto(1L, "<script>alert(1)</script>", ChatSenderRole.ADMIN, now()))) ... doesNotContain("<script>alert(1)</script>").contains("&lt;script&gt;"); }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=ChatControllerTest,ChatTemplateTest test`  
Expected: FAIL / compilation error.

- [ ] **Step 3: Реализовать контроллер, шаблон, CSS и JS**

Шаблон с `fragments/seo/head :: meta`, `fragments/header/header :: header`, `fragments/footer/footer :: footer`, `fragments/scripts :: scripts`; стили в тёмной теме сайта; на мобильных лента и поле ввода на всю ширину. В `chat.html` подключить `chat.js` после `fragments/scripts`.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=ChatControllerTest,ChatTemplateTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/controller/client/ChatController.java src/main/resources/templates/chat.html src/main/resources/templates/fragments src/main/resources/templates/lk.html src/main/resources/static/css src/main/resources/static/js/modules/chat.js src/test/java/ru/tattoo/maxsim/controller/client/ChatControllerTest.java src/test/java/ru/tattoo/maxsim/templates/ChatTemplateTest.java
git commit -m "feat(chat): add user chat page and polling"
```

---

### Task 4: Админский чат `/admin/chat`

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/controller/admin/ChatAdminController.java`
- Create: `src/main/resources/templates/admin-chat.html`
- Create: `src/main/resources/templates/fragments/chat/admin-thread.html`
- Create: `src/main/resources/static/css/pages/admin-chat.css`
- Modify: `src/main/resources/static/css/main.css` (import `pages/admin-chat.css?v=1`)
- Modify: `src/main/resources/templates/admin.html` (ссылка «Чат» в `nav-tabs`, обычный переход `href="/admin/chat"`, не AJAX)
- Test: `src/test/java/ru/tattoo/maxsim/controller/admin/ChatAdminControllerTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/templates/ChatAdminTemplateTest.java`

**Interfaces:**
- Consumes: `ChatService` Task 2, `ChatConversationSummary`, `ChatMessageDto`, `Principal`.
- Produces:
  - `ChatAdminController` (`@RequestMapping("/admin/chat")`):
    - `GET ""` → `admin-chat`, model `conversations = service.listConversations()`.
    - `GET "/{conversationId}"` → `admin-chat`, model `activeConversation`, `conversations`, `adminMessages`; отсутствующий id → `EntityNotFoundException`.
    - `POST "/{conversationId}/messages"` (`@RequestParam String body`, `Principal principal`) → `sendAdminMessage(conversationId, principal.getName(), body)`, `redirect:/admin/chat/{conversationId}`.
    - `GET "/{conversationId}/messages?afterId=0" @ResponseBody` → `messagesForAdmin`.
    - `POST "/{conversationId}/close"` / `POST "/{conversationId}/reopen"` → `redirect:/admin/chat/{conversationId}`.
  - `admin-chat.html`: список диалогов слева, активный диалог справа; форма ответа; кнопки закрыть/открыть; `admin-chat.js` (или расширение `chat.js` параметром `data-thread-owner="admin"`) для polling.
  - `/admin/**` уже требует `ADMIN`; отдельная настройка SecurityConfig не нужна.
  - В `admin.html` пункт `Чат` — обычная ссылка, чтобы страница открывалась целиком.

- [ ] **Step 1: Написать падающие тесты**

```java
class ChatAdminControllerTest {
    @Test void adminSeesConversationList() { ... assertThat(model.get("conversations")).isNotNull(); }
    @Test void adminReplyRedirectsToThread() { ... post("/admin/chat/5/messages").param("body", "Здравствуйте") ... redirectedUrl("/admin/chat/5"); verify(chatService).sendAdminMessage(5L, "admin", "Здравствуйте"); }
    @Test void userCannotOpenAdminChat() { /* @WithMockUser(authorities="USER") -> 403 */ }
    @Test void closeAndReopenCallService() { ... }
}
class ChatAdminTemplateTest {
    @Test void emptyConversationsShowsEmptyState() { ... contains("Пока нет обращений"); }
    @Test void threadShowsMessagesAndReplyForm() { ... contains("Ответить", "name=\"body\""); }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=ChatAdminControllerTest,ChatAdminTemplateTest test`  
Expected: FAIL / compilation error.

- [ ] **Step 3: Реализовать контроллер, шаблон и стили**

Формы с `th:action` (CSRF автоматически); тексты сообщений через `th:text`; для polling использовать тот же `chat.js` с `data-thread="admin"` и `data-conversation-id`. В шапке админ-чата — ссылка «Назад в админку».

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=ChatAdminControllerTest,ChatAdminTemplateTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/controller/admin/ChatAdminController.java src/main/resources/templates/admin-chat.html src/main/resources/templates/fragments/chat src/main/resources/static/css src/main/resources/static/js/modules/chat.js src/main/resources/templates/admin.html src/test/java/ru/tattoo/maxsim/controller/admin/ChatAdminControllerTest.java src/test/java/ru/tattoo/maxsim/templates/ChatAdminTemplateTest.java
git commit -m "feat(chat): add admin chat inbox and replies"
```

---

### Task 5: Навигация, непрочитанные и защита

**Files:**
- Modify: `src/main/resources/templates/fragments/header/nav.html`
- Modify: `src/main/resources/templates/fragments/footer/footer.html`
- Modify: `src/main/resources/templates/lk.html`
- Modify: `src/main/resources/templates/admin.html`
- Modify: `src/main/resources/static/js/modules/actions.js` (если для ссылок нужны data-action — не обязательно)
- Test: `src/test/java/ru/tattoo/maxsim/controller/client/ChatSecurityTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/templates/ChatNavigationTemplateTest.java`

**Interfaces:**
- Consumes: `/chat`, `/admin/chat`, `ChatService.unreadForUser`.
- Produces:
  - ссылки «Чат» только для авторизованных в шапке/футере;
  - в `lk.html` кнопка «Чат» в `profile-actions` (обычная ссылка `/chat`);
  - в `admin.html` ссылка «Чат»;
  - `ChatSecurityTest`: анонимный `/chat` → redirect `/login`; USER `/admin/chat` → 403; USER `/chat` → 200; ADMIN `/admin/chat` → 200.

- [ ] **Step 1: Написать падающие тесты безопасности/навигации**

```java
class ChatSecurityTest {
    @Test void anonymousCannotOpenChat() throws Exception { mockMvc.perform(get("/chat")).andExpect(status().is3xxRedirection()); }
    @Test void userCannotOpenAdminChat() throws Exception { ... with(user("client").authorities(new SimpleGrantedAuthority("USER"))) ... get("/admin/chat") ... status().isForbidden(); }
    @Test void adminCanOpenAdminChat() throws Exception { ... authorities("ADMIN") ... status().isOk(); }
}
class ChatNavigationTemplateTest {
    @Test void authenticatedUserSeesChatLink() { ... contains("href=\"/chat\""); }
    @Test void adminSeesChatAdminLink() { ... contains("href=\"/admin/chat\""); }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=ChatSecurityTest,ChatNavigationTemplateTest test`  
Expected: FAIL.

- [ ] **Step 3: Добавить ссылки и проверить права**

Проверить, что `/chat` не попал в `permitAll`; он должен оставаться под `anyRequest().authenticated()`. Не добавлять `/chat/**` в `permitAll`. Для `/admin/chat` достаточно существующего правила `/admin/**`.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=ChatSecurityTest,ChatNavigationTemplateTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/templates src/test/java/ru/tattoo/maxsim/controller/client/ChatSecurityTest.java src/test/java/ru/tattoo/maxsim/templates/ChatNavigationTemplateTest.java
git commit -m "feat(chat): link chat from public navigation and admin"
```

---

### Task 6: Документация и финальная проверка

**Files:**
- Create: `docs/chat.md`
- Modify: `docs/default-state.md` (раздел про чат/дефолты)
- Test: `./mvnw -q test`

**Interfaces:**
- Consumes: все предыдущие задачи.
- Produces: документация URL, ролей, миграций, ограничений и anti-spam.

- [ ] **Step 1: Описать в `docs/chat.md`**

Содержание: назначение, таблицы, URL, роли, polling, лимит 20 сообщений/10 минут, как закрыть/открыть диалог, где менять тексты.

- [ ] **Step 2: Запустить полный набор тестов**

Run: `./mvnw -q test`  
Expected: `failures=0 errors=0`, количество тестов не меньше предыдущего (292) + новые.

- [ ] **Step 3: Проверить сценарий вручную**

1. Запустить `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`.
2. Войти пользователем, открыть `/chat`, отправить сообщение.
3. Войти администратором, открыть `/admin/chat`, ответить, закрыть/открыть диалог.
4. Проверить, что пользователь не видит чужой диалог и не может открыть `/admin/chat`.
5. Проверить миграцию `create-chat-tables` на локальной MySQL.

- [ ] **Step 4: Commit**

```bash
git add docs/chat.md docs/default-state.md
git commit -m "docs: document internal chat"
```

---

## Self-Review

- **Spec coverage:** схема, сервис, пользовательский/админский чат, polling, права, rate limit, навигация, тесты и документация покрыты задачами 1–6.
- **Type consistency:** `ChatMessageDto` и `ChatConversationSummary` используются одинаково в сервисе, контроллерах и шаблонах; репозиторные методы соответствуют сервису.
- **Review Focus tests:** чужие диалоги — `ChatServiceTest`/`ChatSecurityTest`; XSS — `ChatTemplateTest`; гонка первого сообщения — `ChatServiceTest`; закрытый диалог — `ChatServiceTest`; дубли polling — `ChatPagination`/JS-проверка в ручном сценарии (добавить unit-тест JS при наличии тестового раннера, иначе проверить вручную).
