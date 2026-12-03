package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class MailSettingsTemplateTest {

    @Test
    void mailFragmentTargetsItsOwnWrapperAndTemplatesAreEditable() throws Exception {
        String source = Files.readString(
                Path.of("src/main/resources/templates/fragment-admin/settings.html"));

        assertThat(source).contains(
                "settings-panel mail-settings",
                "data-container-selector=\".mail-settings\"",
                "id=\"smtp-log-panel\"",
                "connectionResult.debugLog",
                "type=\"hidden\" th:field=\"*{id}\"",
                "name=\"password\"",
                "id=\"mail-subject-template\"",
                "th:field=\"*{subjectTemplate}\"",
                "id=\"mail-auto-reply\"",
                "th:field=\"*{autoReply}\"",
                "Шаблоны писем");
        assertThat(source).doesNotContain("ШАБЛОНЫ ПИСЕМ (в разработке)");
        assertThat(source).doesNotContain("В разработке");
    }
}
