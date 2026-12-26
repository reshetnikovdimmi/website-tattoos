package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import ru.tattoo.maxsim.model.ChatConversationStatus;
import ru.tattoo.maxsim.model.ChatSenderRole;
import ru.tattoo.maxsim.model.DTO.ChatConversationSummary;
import ru.tattoo.maxsim.model.DTO.ChatMessageDto;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class ChatAdminTemplateTest {

    private TemplateEngine engine;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        this.engine = templateEngine;
    }

    @Test
    void emptyConversationsShowsEmptyState() {
        String html = processAdminChat(List.of(), null, List.of());

        assertThat(html).contains(
                "Пока нет обращений",
                "Назад в админку",
                "href=\"/admin\"");
        assertThat(html).doesNotContain("name=\"body\"", "action=\"/admin/chat/");
    }

    @Test
    void threadShowsMessagesAndReplyForm() {
        ChatConversationSummary summary = summary(5L, "client", "client@example.com",
                "Здравствуйте", 1L, ChatConversationStatus.OPEN);
        ChatMessageDto message = new ChatMessageDto(
                1L, "Здравствуйте", ChatSenderRole.USER, LocalDateTime.of(2026, 12, 24, 12, 0));

        String html = processAdminChat(List.of(summary), summary, List.of(message));

        assertThat(html).contains(
                "client",
                "client@example.com",
                "Здравствуйте",
                "href=\"/admin/chat/5\"",
                "is-active",
                "Ответить",
                "name=\"body\"",
                "maxlength=\"4000\"",
                "required",
                "action=\"/admin/chat/5/messages\"",
                "method=\"post\"",
                "action=\"/admin/chat/5/close\"",
                "Закрыть",
                "data-thread=\"admin\"",
                "data-conversation-id=\"5\"",
                "data-chat-messages",
                "data-message-id=\"1\"");
    }

    @Test
    void closedConversationShowsReopenActionAndEmptyMessagesState() {
        ChatConversationSummary closed = summary(6L, "client", "client@example.com",
                null, 0L, ChatConversationStatus.CLOSED);

        String html = processAdminChat(List.of(closed), closed, List.of());

        assertThat(html).contains(
                "Закрыт",
                "action=\"/admin/chat/6/reopen\"",
                "Открыть",
                "Сообщений пока нет");
        assertThat(html).doesNotContain("action=\"/admin/chat/6/close\"");
    }

    @Test
    void messageAndPreviewAreEscapedAsText() {
        ChatConversationSummary summary = summary(5L, "client", "client@example.com",
                "<img src=x onerror=alert(1)>", 1L, ChatConversationStatus.OPEN);
        ChatMessageDto message = new ChatMessageDto(
                2L, "<script>alert(1)</script>", ChatSenderRole.USER, LocalDateTime.of(2026, 12, 24, 12, 0));

        String html = processAdminChat(List.of(summary), summary, List.of(message));

        assertThat(html)
                .doesNotContain("<script>alert(1)</script>")
                .doesNotContain("<img src=x onerror=alert(1)>")
                .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
                .contains("&lt;img src=x onerror=alert(1)&gt;");
    }

    @Test
    void adminThreadLoadsSharedPollingModuleAfterMainScripts() {
        ChatConversationSummary summary = summary(5L, "client", "client@example.com",
                "Здравствуйте", 1L, ChatConversationStatus.OPEN);
        ChatMessageDto message = new ChatMessageDto(
                1L, "Здравствуйте", ChatSenderRole.USER, LocalDateTime.of(2026, 12, 24, 12, 0));

        String html = processAdminChat(List.of(summary), summary, List.of(message));

        assertThat(html).contains(
                "/static/js/modules/chat.js",
                "data-thread=\"admin\"",
                "data-conversation-id=\"5\"");
        assertThat(html.indexOf("/static/js/modules/chat.js"))
                .isGreaterThan(html.indexOf("/static/js/main.js"));
    }

    @Test
    void adminChatTemplatesHaveNoInlineHandlersOrStyles() throws Exception {
        String template = Files.readString(Path.of("src/main/resources/templates/admin-chat.html"));
        String thread = Files.readString(
                Path.of("src/main/resources/templates/fragments/chat/admin-thread.html"));

        assertThat(template).doesNotContain("onclick=", " style=", "onsubmit=");
        assertThat(thread).doesNotContain("onclick=", " style=", "onsubmit=");
    }

    @Test
    void adminChatCssIsImportedFromMainStylesheet() throws Exception {
        String mainCss = Files.readString(Path.of("src/main/resources/static/css/main.css"));

        assertThat(mainCss).contains("pages/admin-chat.css?v=1");
    }

    @Test
    void adminPageLinksToChatAsFullPageNavigation() throws Exception {
        String admin = Files.readString(Path.of("src/main/resources/templates/admin.html"));

        assertThat(admin).contains("<a class=\"nav-link\" href=\"/admin/chat\"><p>Чат</p></a>");
        assertThat(admin).doesNotContainPattern(
                "data-action=\"admin-fragment\"[^>]*href=\"/admin/chat\"");
        assertThat(admin).containsPattern(
                Pattern.compile("href=\"/admin/chat\""));
    }

    @Test
    void sharedChatScriptSupportsAdminPollingContract() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/modules/chat.js"));

        assertThat(js).contains(
                "/admin/chat/",
                "data-conversation-id",
                "data-thread");
        assertThat(js).doesNotContain("innerHTML", "insertAdjacentHTML");
    }

    private String processAdminChat(List<ChatConversationSummary> conversations,
                                    ChatConversationSummary activeConversation,
                                    List<ChatMessageDto> messages) {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());

        Map<String, Object> variables = new HashMap<>();
        variables.put("conversations", conversations);
        variables.put("activeConversation", activeConversation);
        variables.put("adminMessages", messages);
        variables.put("_csrf", new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "test-token"));
        return engine.process("admin-chat", new WebContext(exchange, Locale.ROOT, variables));
    }

    private static ChatConversationSummary summary(long id, String login, String email,
                                                   String lastMessage, long unread,
                                                   ChatConversationStatus status) {
        return new ChatConversationSummary(id, login, email, lastMessage,
                LocalDateTime.of(2026, 12, 24, 12, 0), unread, status);
    }
}
