package ru.tattoo.maxsim.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(
            @Value("${app.cache.site-chrome-ttl:PT5M}") String siteChromeTtl,
            @Value("${app.cache.site-chrome-max-size:100}") long maxSize) {
        CaffeineCacheManager manager = new CaffeineCacheManager("siteChrome");
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(Duration.parse(siteChromeTtl))
                .maximumSize(maxSize)
                .recordStats());
        return manager;
    }
}
