package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LkTemplateContractTest {

    @Test
    void cabinetUploadsHaveConfiguredMultipartLimits() throws Exception {
        String properties = Files.readString(Path.of("src/main/resources/application.properties"));

        assertThat(properties).contains(
                "spring.servlet.multipart.max-file-size",
                "spring.servlet.multipart.max-request-size");
    }

    @Test
    void readonlyLoginHasAVisualState() throws Exception {
        String css = Files.readString(Path.of("src/main/resources/static/css/pages/lk-wrapper.css"));

        assertThat(css).contains("input[readonly]");
    }

    @Test
    void reviewResetUsesActualCabinetElementIds() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/modules/image.js"));

        assertThat(js).contains("getElementById('reviewPlaceholder')");
        assertThat(js).contains("closest('.image-preview')");
        assertThat(js).doesNotContain("getElementById('review-placeholder')");
    }

    @Test
    void publicAjaxSuccessDoesNotRequireAdminOnlyReinitHelpers() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/modules/forms.js"));

        assertThat(js).contains(
                "typeof window.reinitSetBg === 'function'",
                "typeof window.reinitAfterFragmentUpdate === 'function'");
        assertThat(js).doesNotContain("\n                reinitSetBg();");
        assertThat(js).doesNotContain("\n                reinitAfterFragmentUpdate(containerSelector);");
    }

    @Test
    void publicScriptsBundleIncludesAjaxFormsHandler() throws Exception {
        String scripts = Files.readString(Path.of("src/main/resources/templates/fragments/scripts.html"));

        assertThat(scripts).contains("modules/forms.js");
    }

    @Test
    void cabinetUsesWorkingPreviewAndResetHandlers() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/lk.js"));

        assertThat(js).contains(
                "function handleAdminImageUpload",
                "adminPreviewImage",
                "adminPlaceholder",
                "adminFileInput");
        assertThat(js).doesNotContain("getElementById('previewimage')");
    }

    @Test
    void cabinetFormsUseRootRelativeUrls() throws Exception {
        String html = Files.readString(Path.of("src/main/resources/templates/fragment-lk.html"));

        assertThat(html).contains(
                "action=\"/lk/update/profile\"",
                "action=\"/lk/reviews/import\"");
    }

    @Test
    void lkFaviconUsesTheClasspathUrl() throws Exception {
        String html = Files.readString(Path.of("src/main/resources/templates/lk.html"));

        assertThat(html).contains("@{/img/logo.png}");
    }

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
