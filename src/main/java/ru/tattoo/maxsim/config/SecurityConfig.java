package ru.tattoo.maxsim.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import ru.tattoo.maxsim.service.RateLimitService;
import ru.tattoo.maxsim.model.UserRole;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, RequestCache requestCache,
                                                   LoginRateLimitFilter loginRateLimitFilter,
                                                   RateLimitService rateLimitService) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/**").hasAuthority(UserRole.ADMIN.toString())
                        .requestMatchers(
                                "/",
                                "/css/**",
                                "/mail",
                                "/index",
                                "/registration",
                                "/error",
                                "/gallery/**",
                                "/sketches/**",
                                "/reviews",
                                "/process-registration",
                                "/about-me",
                                "/blog",
                                "/contact/**",
                                "/booking",
                                "/booking/**",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/sitemap.xml",
                                "/api/sitemap",
                                "/webjars/**",
                                "/js/**",
                                "/images/**",
                                "/actuator/health",
                                "/actuator/health/**",
                                "/fonts/**",
                                "/favicon.ico",
                                "/robots.txt"

                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .requestCache(cache -> cache.requestCache(requestCache))
                .addFilterBefore(loginRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(customSuccessHandler(requestCache, rateLimitService))
                        .permitAll()
                )
                .exceptionHandling(exceptions -> exceptions
                        .accessDeniedHandler(new CsrfAccessDeniedHandler()))
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)
                );

        return http.build();
    }

    @Bean
    public RequestCache requestCache() {
        return new HttpSessionRequestCache();
    }

    @Bean
    public AuthenticationSuccessHandler customSuccessHandler(RequestCache requestCache,
                                                             RateLimitService rateLimitService) {
        return new CustomAuthenticationSuccessHandler(requestCache, rateLimitService);
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return web -> web.ignoring().requestMatchers(
                "/resources/**",
                "/static/**",
                "/public/**",
                "/uploads/**",
                "/img/**"
        );
    }
}
