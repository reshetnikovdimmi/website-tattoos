package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class MobileMenuScriptTest {

    @Test
    void openMenuRemovesInertAndCloseMenuRestoresIt() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/modules/ui.js"));
        String open = js.substring(js.indexOf("function openMenu()"), js.indexOf("function closeMenu()"));
        String close = js.substring(js.indexOf("function closeMenu()"), js.indexOf("// Namespace"));

        assertThat(open).contains("removeAttr('inert')").doesNotContain("attr('inert', '')");
        assertThat(close).contains("attr('inert', '')").doesNotContain("removeAttr('inert')");
        assertThat(js).contains(".mobile-menu-close, .mobile-menu-overlay, .mobile-nav a",
                "if (e.key === 'Escape') closeMenu();");
    }
}
