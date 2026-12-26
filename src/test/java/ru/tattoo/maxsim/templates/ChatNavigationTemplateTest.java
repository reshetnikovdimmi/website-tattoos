package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class ChatNavigationTemplateTest {

    private static final Path HEADER_NAV =
            Path.of("src/main/resources/templates/fragments/header/nav.html");
    private static final Path FOOTER =
            Path.of("src/main/resources/templates/fragments/footer/footer.html");
    private static final Path LK = Path.of("src/main/resources/templates/lk.html");
    private static final Path ADMIN = Path.of("src/main/resources/templates/admin.html");

    @Test
    void authenticatedUserSeesChatLink() throws Exception {
        String nav = Files.readString(HEADER_NAV);
        String footer = Files.readString(FOOTER);

        assertThat(nav).contains("href=\"/chat\"");
        assertThat(footer).contains("href=\"/chat\"");
        // Header and footer chat links are rendered for authenticated users only.
        assertThat(nav).containsPattern(Pattern.compile(
                "<li\\s+sec:authorize=\"isAuthenticated\\(\\)\"[^>]*>\\s*<a href=\"/chat\">Чат</a>"));
        assertThat(footer).containsPattern(Pattern.compile(
                "<a\\s+sec:authorize=\"isAuthenticated\\(\\)\"\\s+href=\"/chat\">Чат</a>"));
    }

    @Test
    void chatLinksInHeaderAndFooterAreGuardedForAnonymousUsers() throws Exception {
        String nav = Files.readString(HEADER_NAV);
        String footer = Files.readString(FOOTER);

        // Exactly one chat link per shared header/footer fragment, and every
        // occurrence is covered by the authenticated-only guard checked above.
        assertThat(countOccurrences(nav, "href=\"/chat\"")).isEqualTo(1);
        assertThat(countOccurrences(footer, "href=\"/chat\"")).isEqualTo(1);
        assertThat(nav).doesNotContainPattern(
                "sec:authorize=\"!isAuthenticated\\(\\)\"[^>]*href=\"/chat\"");
        assertThat(footer).doesNotContainPattern(
                "sec:authorize=\"!isAuthenticated\\(\\)\"[^>]*href=\"/chat\"");
    }

    @Test
    void cabinetProfileActionsContainsPlainChatLink() throws Exception {
        String lk = Files.readString(LK);

        assertThat(lk).contains("profile-actions");
        assertThat(lk).containsPattern(Pattern.compile(
                "<a\\s+class=\"action-btn\"\\s+href=\"/chat\"\\s+sec:authorize=\"isAuthenticated\\(\\)\">"));
        assertThat(lk).doesNotContainPattern(
                "data-action=\"[^\"]+\"[^>]*href=\"/chat\"");

        int actions = lk.indexOf("profile-actions");
        int chatLink = lk.indexOf("href=\"/chat\"");
        int actionsEnd = lk.indexOf("</aside>", actions);
        assertThat(chatLink).isGreaterThan(actions);
        assertThat(chatLink).isLessThan(actionsEnd);
    }

    @Test
    void adminSeesChatAdminLink() throws Exception {
        String admin = Files.readString(ADMIN);

        assertThat(admin).contains("href=\"/admin/chat\"");
        assertThat(admin).containsPattern(Pattern.compile(
                "<a\\s+class=\"nav-link\"\\s+href=\"/admin/chat\"><p>Чат</p></a>"));
        assertThat(admin).doesNotContainPattern(
                "data-action=\"admin-fragment\"[^>]*href=\"/admin/chat\"");
    }

    @Test
    void chatNavigationTemplatesHaveNoInlineHandlersOrStyles() throws Exception {
        for (Path template : List.of(HEADER_NAV, FOOTER, LK, ADMIN)) {
            String html = Files.readString(template);
            assertThat(html)
                    .as("no inline handlers/styles in %s", template)
                    .doesNotContain("onclick=", "onsubmit=", " style=");
        }
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }
}
