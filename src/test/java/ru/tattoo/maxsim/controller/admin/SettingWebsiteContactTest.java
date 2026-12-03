package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.model.SettingWebsite;
import ru.tattoo.maxsim.service.HtmlSanitizerService;
import ru.tattoo.maxsim.service.interf.ContactInfoService;
import ru.tattoo.maxsim.service.interf.SettingWebsiteService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SettingWebsiteContactTest {

    private final SettingWebsiteController controller = new SettingWebsiteController();
    private final ContactInfoService contactInfoService = mock(ContactInfoService.class);
    private final SettingWebsiteService settingWebsiteService = mock(SettingWebsiteService.class);
    private final HtmlSanitizerService htmlSanitizerService = mock(HtmlSanitizerService.class);

    @Test
    void contactSaveReturnsContactFragmentAndRefreshesFooterData() throws Exception {
        ReflectionTestUtils.setField(controller, "contactInfoService", contactInfoService);
        ReflectionTestUtils.setField(controller, "htmlSanitizerService", htmlSanitizerService);

        ContactInfo contact = new ContactInfo();
        contact.setId(1L);
        contact.setTell("+7 900 000-00-00");
        when(contactInfoService.findAll()).thenReturn(List.of(contact));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.createContact(contact, model);

        verify(contactInfoService).create(contact);
        assertThat(view).isEqualTo("fragment-admin/settings::contact-admin");
        assertThat(model.get("contactInfo")).isSameAs(contact);
    }

    @Test
    void footerSaveReturnsExistingFooterFragment() throws Exception {
        ReflectionTestUtils.setField(controller, "contactInfoService", contactInfoService);
        ReflectionTestUtils.setField(controller, "settingWebsiteService", settingWebsiteService);
        when(contactInfoService.findAll()).thenReturn(List.of());
        when(settingWebsiteService.findAll()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.createFooter(new SettingWebsite(), model);

        assertThat(view).isEqualTo("fragments::footer");
        assertThat(model.get("setting")).isNotNull();
        assertThat(model.get("contactInfo")).isNull();
    }

    @Test
    void footerFragmentUsesCurrentContactData() {
        ReflectionTestUtils.setField(controller, "contactInfoService", contactInfoService);
        ReflectionTestUtils.setField(controller, "settingWebsiteService", settingWebsiteService);
        when(contactInfoService.findAll()).thenReturn(List.of());
        when(settingWebsiteService.findAll()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.getFooterFragment(model);

        assertThat(view).isEqualTo("fragments::footer");
        assertThat(model.get("contactInfo")).isNull();
        assertThat(model.get("setting")).isNotNull();
    }
}
