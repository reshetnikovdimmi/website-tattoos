package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import ru.tattoo.maxsim.config.CacheConfig;
import ru.tattoo.maxsim.model.SettingWebsite;
import ru.tattoo.maxsim.repository.ContactInfoRepository;
import ru.tattoo.maxsim.repository.SettingWebsiteRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(classes = {CacheConfig.class, SiteChromeServiceCacheTest.TestConfig.class})
class SiteChromeServiceCacheTest {

    @Autowired
    private SiteChromeService siteChromeService;

    @Autowired
    private ContactInfoRepository contactInfoRepository;

    @Autowired
    private SettingWebsiteRepository settingWebsiteRepository;

    @Autowired
    private CacheManager cacheManager;

    @Test
    void secondLoadUsesCacheAndEvictForcesReload() {
        when(contactInfoRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(settingWebsiteRepository.findAll()).thenReturn(List.of(new SettingWebsite()));

        siteChromeService.load();
        siteChromeService.load();

        verify(contactInfoRepository, times(1)).findTopByOrderByIdDesc();
        verify(settingWebsiteRepository, times(1)).findAll();

        siteChromeService.evict();
        siteChromeService.load();

        verify(contactInfoRepository, times(2)).findTopByOrderByIdDesc();
        verify(settingWebsiteRepository, times(2)).findAll();
        assertThat(cacheManager.getCache("siteChrome")).isNotNull();
        var nativeCache = ((CaffeineCache) cacheManager.getCache("siteChrome")).getNativeCache();
        assertThat(nativeCache.policy().expireAfterWrite().orElseThrow().getExpiresAfter())
                .isEqualTo(java.time.Duration.ofMinutes(5));
    }

    @Configuration
    static class TestConfig {
        @Bean
        ContactInfoRepository contactInfoRepository() {
            return mock(ContactInfoRepository.class);
        }

        @Bean
        SettingWebsiteRepository settingWebsiteRepository() {
            return mock(SettingWebsiteRepository.class);
        }

        @Bean
        SiteChromeService siteChromeService(ContactInfoRepository contactInfoRepository,
                                            SettingWebsiteRepository settingWebsiteRepository) {
            return new SiteChromeService(contactInfoRepository, settingWebsiteRepository);
        }
    }
}
