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
import ru.tattoo.maxsim.model.ChatSenderRole;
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

class ChatTemplateTest {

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
    void emptyChatShowsFormAndEmptyState() {
        String html = processChat(List.of(), 0L);

        assertThat(html).contains(
                "Напишите сообщение",
                "name=\"body\"",
                "maxlength=\"4000\"",
                "required",
                "action=\"/lk/chat/messages\"",
                "method=\"post\"",
                "chat-empty");
        assertThat(html).doesNotContain("chat-message--admin");
    }

    @Test
    void messageIsEscapedAsText() {
        ChatMessageDto message = new ChatMessageDto(
                1L, "<script>alert(1)</script>", ChatSenderRole.ADMIN, LocalDateTime.of(2026, 12, 24, 12, 0));

        String html = processChat(List.of(message), 1L);

        assertThat(html)
                .doesNotContain("<script>alert(1)</script>")
                .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
                .contains("chat-message--admin")
                .contains("data-message-id=\"1\"")
                .contains("Мастер");
    }

    @Test
    void chatFragmentDeclaresPollingContractAndLkLoadsChatModule() throws Exception {
        String html = processChat(List.of(), 0L);

        assertThat(html).contains(
                "data-thread=\"user\"",
                "data-messages-url=\"/lk/chat/messages\"",
                "data-chat-messages");
        String lk = Files.readString(Path.of("src/main/resources/templates/lk.html"));
        assertThat(lk).contains("/static/js/modules/chat.js");
        assertThat(lk.indexOf("/static/js/modules/chat.js"))
                .isGreaterThan(lk.indexOf("/static/js/main.js"));
        assertThat(lk).contains("id=\"user-chat\"");
        String lkJs = Files.readString(Path.of("src/main/resources/static/js/lk.js"));
        assertThat(lkJs).contains("/lk/chat");
        assertThat(lkJs).contains("hideContentHeader()", "showContentHeader()");
    }

    @Test
    void chatTemplateHasNoInlineHandlersOrStyles() throws Exception {
        String template = Files.readString(Path.of("src/main/resources/templates/fragment-lk.html"));
        int chatFragment = template.indexOf("th:fragment=\"chat-fragment\"");
        assertThat(chatFragment).isGreaterThan(0);
        assertThat(template.substring(chatFragment)).doesNotContain("onclick=", " style=", "onsubmit=");
    }

    @Test
    void chatScriptPollsNewMessagesAndRendersTextSafely() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/modules/chat.js"));

        assertThat(js).contains(
                "/lk/chat/messages?afterId=",
                "data-messages-url",
                "reset: reset",
                "document.createElement",
                "textContent",
                "new Set()",
                "5000");
        assertThat(js).doesNotContain("innerHTML", "insertAdjacentHTML");
    }

    @Test
    void chatCssIsImportedFromMainStylesheet() throws Exception {
        String mainCss = Files.readString(Path.of("src/main/resources/static/css/main.css"));

        assertThat(mainCss).contains("pages/chat.css?v=");
    }

    @Test
    void chatLinksInHeaderFooterAndCabinetRequireAuthentication() throws Exception {
        String lk = Files.readString(Path.of("src/main/resources/templates/lk.html"));
        String nav = Files.readString(Path.of("src/main/resources/templates/fragments/header/nav.html"));
        String footer = Files.readString(Path.of("src/main/resources/templates/fragments/footer/footer.html"));

        assertThat(nav).contains("sec:authorize=\"isAuthenticated()\"");
        assertThat(nav).contains("<a href=\"/lk?tab=chat\">Чат</a>");
        assertThat(footer).contains(
                "<a sec:authorize=\"isAuthenticated()\" href=\"/lk?tab=chat\">Чат</a>");
        assertThat(lk).contains("id=\"user-chat\"");
        assertThat(lk).contains("profile-actions");
    }

    private String processChat(List<ChatMessageDto> messages, long unread) {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());

        Map<String, Object> variables = new HashMap<>();
        variables.put("chatMessages", messages);
        variables.put("unread", unread);
        variables.put("_csrf", new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "test-token"));
        return engine.process("test/chat-fragment-wrapper", new WebContext(exchange, Locale.ROOT, variables));
    }
}
