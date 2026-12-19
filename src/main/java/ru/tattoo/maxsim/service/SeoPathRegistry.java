package ru.tattoo.maxsim.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import ru.tattoo.maxsim.model.SeoPath;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Discovers public GET page routes from Spring MVC mappings. A newly added public controller
 * appears in the SEO admin automatically, without editing a hardcoded sitemap list.
 */
@Service
public class SeoPathRegistry {

    private static final Map<String, String> LABELS = Map.of(
            "/", "Главная",
            "/gallery", "Галерея",
            "/sketches", "Эскизы",
            "/about-me", "О мастере",
            "/blog", "Блог",
            "/reviews", "Отзывы",
            "/contact", "Контакты"
    );

    private static final Map<String, String[]> META = Map.of(
            "/", new String[]{"1.0", "daily"},
            "/gallery", new String[]{"0.8", "weekly"},
            "/sketches", new String[]{"0.8", "monthly"},
            "/about-me", new String[]{"0.8", "monthly"},
            "/blog", new String[]{"0.8", "weekly"},
            "/reviews", new String[]{"0.8", "monthly"},
            "/contact", new String[]{"0.8", "monthly"}
    );

    private static final List<String> KNOWN_ORDER = List.of(
            "/", "/gallery", "/sketches", "/about-me", "/blog", "/reviews", "/contact"
    );

    private static final List<String> PRIVATE_ROBOTS_PATHS = List.of(
            "/admin", "/lk", "/login", "/registration",
            "/user-info", "/user-tattoos", "/profile-editing", "/api/"
    );

    private static final Map<String, String> PRIVATE_LABELS = Map.of(
            "/admin", "Админ-панель",
            "/lk", "Личный кабинет",
            "/login", "Вход",
            "/registration", "Регистрация",
            "/user-info", "Данные пользователя",
            "/user-tattoos", "Татуировки пользователя",
            "/profile-editing", "Редактирование профиля",
            "/api/", "API"
    );

    private final ObjectProvider<RequestMappingHandlerMapping> handlerMappingProvider;

    public SeoPathRegistry(@Qualifier("requestMappingHandlerMapping") ObjectProvider<RequestMappingHandlerMapping> handlerMappingProvider) {
        this.handlerMappingProvider = handlerMappingProvider;
    }

    public List<SeoPath> publicPages() {
        Map<String, SeoPath> found = new LinkedHashMap<>();
        RequestMappingHandlerMapping mapping = handlerMappingProvider.getIfAvailable();
        if (mapping != null) {
            mapping.getHandlerMethods().forEach((info, handler) -> {
                if (!isPageMapping(info, handler)) {
                    return;
                }
                for (String pattern : info.getPatternValues()) {
                    String path = normalize(pattern);
                    if (isPublicPagePath(path)) {
                        found.putIfAbsent(path, publicPath(path));
                    }
                }
            });
        }
        if (found.isEmpty()) {
            KNOWN_ORDER.forEach(path -> found.put(path, publicPath(path)));
        }
        List<SeoPath> result = new ArrayList<>(found.values());
        result.sort(Comparator.comparingInt(this::order));
        return result;
    }

    public List<SeoPath> robotsPaths() {
        List<SeoPath> result = new ArrayList<>(publicPages());
        for (String path : PRIVATE_ROBOTS_PATHS) {
            result.add(new SeoPath(path, PRIVATE_LABELS.getOrDefault(path, path),
                    "0.0", "never", false, true));
        }
        return result;
    }

    public List<SeoPath> allPaths() {
        return robotsPaths();
    }

    private boolean isPageMapping(RequestMappingInfo info, HandlerMethod handler) {
        Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
        if (!methods.isEmpty() && !methods.contains(RequestMethod.GET)) {
            return false;
        }
        if (!info.getParamsCondition().getExpressions().isEmpty()) {
            return false;
        }
        if (handler.getMethodAnnotation(ResponseBody.class) != null
                || handler.getBeanType().isAnnotationPresent(RestController.class)) {
            return false;
        }
        return true;
    }

    private boolean isPublicPagePath(String path) {
        if (path == null || !path.startsWith("/") || path.contains("{") || path.contains("*")
                || path.contains(".")) {
            return false;
        }
        if (path.equals("/error") || path.startsWith("/admin") || path.startsWith("/api")
                || path.startsWith("/lk") || path.startsWith("/images")
                || path.startsWith("/static") || path.startsWith("/uploads")) {
            return false;
        }
        return !path.equals("/login") && !path.equals("/registration")
                && !path.equals("/profile-editing") && !path.equals("/user-info")
                && !path.equals("/user-tattoos");
    }

    private SeoPath publicPath(String path) {
        String[] meta = META.getOrDefault(path, new String[]{"0.8", "monthly"});
        return new SeoPath(path, LABELS.getOrDefault(path, path), meta[0], meta[1], true, false);
    }

    private String normalize(String path) {
        if (path == null || path.isEmpty()) {
            return "/";
        }
        String value = path.startsWith("/") ? path : "/" + path;
        return value.length() > 1 ? value.replaceAll("/+$", "") : "/";
    }

    private int order(SeoPath page) {
        int index = KNOWN_ORDER.indexOf(page.path());
        return index >= 0 ? index : KNOWN_ORDER.size() + page.path().hashCode();
    }
}
