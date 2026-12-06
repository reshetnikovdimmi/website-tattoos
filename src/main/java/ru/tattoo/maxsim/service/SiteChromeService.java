package ru.tattoo.maxsim.service;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.repository.ContactInfoRepository;
import ru.tattoo.maxsim.repository.SettingWebsiteRepository;

@Service
@RequiredArgsConstructor
public class SiteChromeService {

    private final ContactInfoRepository contactInfoRepository;
    private final SettingWebsiteRepository settingWebsiteRepository;

    @Cacheable(cacheNames = "siteChrome", sync = true)
    public SiteChrome load() {
        return new SiteChrome(
                contactInfoRepository.findTopByOrderByIdDesc().orElse(null),
                settingWebsiteRepository.findAll());
    }

    @CacheEvict(cacheNames = "siteChrome", allEntries = true)
    public void evict() {
    }
}
