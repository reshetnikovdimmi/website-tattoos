package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class FormMarkupTest {

    private static final Pattern FORM = Pattern.compile("<form\\b.*?</form>", Pattern.DOTALL);
    private static final Pattern OPENING_TAG = Pattern.compile("<form\\b[^>]*>", Pattern.DOTALL);

    @Test
    void everyAjaxFormHasStandardAttributes() throws IOException {
        List<String> violations = new ArrayList<>();
        int ajaxForms = 0;

        try (Stream<Path> files = Files.walk(Path.of("src/main/resources/templates"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".html")).toList()) {
                String html = Files.readString(file);
                Matcher matcher = FORM.matcher(html);
                while (matcher.find()) {
                    Matcher tagMatcher = OPENING_TAG.matcher(matcher.group());
                    if (!tagMatcher.find()) continue;

                    String tag = tagMatcher.group().replaceAll("\\s+", " ");
                    if (!tag.contains("submitForm")) continue;
                    ajaxForms++;

                    List<String> missing = new ArrayList<>();
                    if (!tag.contains("onsubmit=\"submitForm(event)\"")) missing.add("onsubmit");
                    if (!tag.contains("data-fragment-name=")) missing.add("data-fragment-name");
                    if (!tag.contains("data-container-selector=")) missing.add("data-container-selector");
                    if (!tag.contains("app-form")) missing.add("app-form");

                    if (matcher.group().contains("type=\"file\"") && !tag.contains("enctype=\"multipart/form-data\"")) {
                        missing.add("enctype");
                    }

                    if (!missing.isEmpty()) {
                        violations.add(file + ": " + missing + " in " + tag);
                    }
                }
            }
        }

        assertThat(ajaxForms).isGreaterThan(20);
        assertThat(violations).isEmpty();
    }
}
