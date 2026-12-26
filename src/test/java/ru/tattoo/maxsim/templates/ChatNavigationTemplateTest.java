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

        assertThat(nav).contains("href=\"/lk?tab=chat\"");
        assertThat(footer).contains("href=\"/lk?tab=chat\"");
        assertThat(nav).contains("sec:authorize=\"isAuthenticated()\"");
        assertThat(nav).contains("<a href=\"/lk?tab=chat\">Чат</a>");
        assertThat(footer).contains(
                "<a sec:authorize=\"isAuthenticated()\" href=\"/lk?tab=chat\">Чат</a>");
    }

    @Test
    void chatLinksInHeaderAndFooterAreGuardedForAnonymousUsers() throws Exception {
        String nav = Files.readString(HEADER_NAV);
        String footer = Files.readString(FOOTER);

        assertThat(countOccurrences(nav, "href=\"/lk?tab=chat\"")).isEqualTo(1);
        assertThat(countOccurrences(footer, "href=\"/lk?tab=chat\"")).isEqualTo(1);
        assertThat(nav).doesNotContainPattern(
                "sec:authorize=\"!isAuthenticated\\(\\)\"[^>]*href=\"/lk\\?tab=chat\"");
        assertThat(footer).doesNotContainPattern(
                "sec:authorize=\"!isAuthenticated\\(\\)\"[^>]*href=\"/lk\\?tab=chat\"");
    }

    @Test
    void cabinetProfileActionsContainsChatFragmentButton() throws Exception {
        String lk = Files.readString(LK);

        assertThat(lk).contains("profile-actions");
        assertThat(lk).containsPattern(Pattern.compile(
                "<button\\s+class=\"action-btn\"\\s+id=\"user-chat\"\\s+type=\"button\">"));
        assertThat(lk).contains("modules/chat.js");
        assertThat(lk).doesNotContain("href=\"/lk?tab=chat\"");

        int actions = lk.indexOf("profile-actions");
        int chatButton = lk.indexOf("id=\"user-chat\"");
        int actionsEnd = lk.indexOf("</aside>", actions);
        assertThat(chatButton).isGreaterThan(actions);
        assertThat(chatButton).isLessThan(actionsEnd);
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
