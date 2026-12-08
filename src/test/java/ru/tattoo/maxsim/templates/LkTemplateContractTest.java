package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LkTemplateContractTest {

    @Test
    void cabinetDefinesDeleteHandlersForTattoosAndReviews() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/lk.js"));

        assertThat(js).contains(
                "function deleteTattoo",
                "function deleteReview",
                "/lk/tattoos/delete",
                "/lk/reviews/delete");
    }

    @Test
    void lkPageInitializesCsrfForAjaxForms() throws Exception {
        String html = Files.readString(Path.of("src/main/resources/templates/lk.html"));

        assertThat(html).contains(
                "meta name=\"_csrf\"",
                "meta name=\"_csrf_header\"");
    }

    @Test
    void logoutFormUsesCsrfParameterName() throws Exception {
        String html = Files.readString(Path.of("src/main/resources/templates/lk.html"));

        assertThat(html).contains("${_csrf.parameterName}");
    }

    @Test
    void cabinetReviewFormBindsTheCommentProperty() throws Exception {
        String html = Files.readString(Path.of("src/main/resources/templates/fragment-lk.html"));

        assertThat(html).contains("th:object=\"${reviewsEntity}\"");
        assertThat(html).contains("th:field=\"*{comment}\"");
    }
}
