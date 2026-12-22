package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.model.SettingWebsite;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.service.HtmlSanitizerService;
import ru.tattoo.maxsim.service.SiteChromeService;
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
    private final SiteChromeService siteChromeService = mock(SiteChromeService.class);

    @Test
    void contactSaveReturnsContactFragmentAndRefreshesFooterData() throws Exception {
        ReflectionTestUtils.setField(controller, "contactInfoService", contactInfoService);
        ReflectionTestUtils.setField(controller, "htmlSanitizerService", htmlSanitizerService);
        ReflectionTestUtils.setField(controller, "siteChromeService", siteChromeService);

        ContactInfo contact = new ContactInfo();
        contact.setId(1L);
        contact.setTell("+7 900 000-00-00");
        when(siteChromeService.load()).thenReturn(new SiteChrome(contact, List.of()));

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
        ReflectionTestUtils.setField(controller, "siteChromeService", siteChromeService);
        when(siteChromeService.load()).thenReturn(new SiteChrome(null, List.of()));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.createFooter(new SettingWebsite(), model);

        assertThat(view).isEqualTo("fragments/footer/footer::footer");
        assertThat(model.get("setting")).isNotNull();
        assertThat(model.get("contactInfo")).isNull();
    }

    @Test
    void footerFragmentUsesCurrentContactData() {
        ReflectionTestUtils.setField(controller, "siteChromeService", siteChromeService);
        when(siteChromeService.load()).thenReturn(new SiteChrome(null, List.of()));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.getFooterFragment(model);

        assertThat(view).isEqualTo("fragments/footer/footer::footer");
        assertThat(model.get("contactInfo")).isNull();
        assertThat(model.get("setting")).isNotNull();
    }
}
