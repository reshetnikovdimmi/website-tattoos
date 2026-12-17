# PROMPT_SEO_ADMIN — промт для исполнителя

> Сначала прочитай `SPEC_SEO.md` и `.dsh/skills/seo-admin/SKILL.md`.

Ты работаешь с Java/Spring Boot/Thymeleaf проектом `website-tattoos`.
Нужно менять SEO-метаданные и индексацию строго по правилам ниже.

## Правила

- Хранение SEO: только `SettingWebsite` (`setting_website`).
- Секции страниц: `home-title`, `gallery-title`, `sketchers-title`, `blog-title`,
  `reviews-title`, `about-title`, `contact-title`.
- Индексация: `section=sitemap` (`title=true/false`, `description=пути`) и
  `section=robots` (`description=robots.txt`).
- Не создавать `SeoSettings`-таблицу, `SeoSettingsRepository`, `XmlUrl*`,
  `SitemapController`, `SeoAdminController`.
- Один контроллер: `SeoController` для `/sitemap.xml`, `/robots.txt` и
  `/admin/seo/sitemap`, `/admin/seo/robots`.
- Один мета-объект страницы: `SeoMeta`.
- Один head-фрагмент: `fragments/seo/head.html`.
- Все формы SEO отправляют скрытые `id` и `section`.
- Для приватных страниц: `noindex,nofollow`, без canonical/JSON-LD.

## Порядок работы

1. `git status --short`; найди текущие SEO-классы.
2. Если добавлена новая SEO-секция — добавь строку через Liquibase и карточку в
   `fragment-admin/settings.html` внутри `description-grid`.
3. Если меняется индексация — правь `SeoSettingsService` и `SeoController`,
   не создавай новую таблицу.
4. Проверь, что `SeoMeta` читает секцию страницы из `SettingWebsite` и не падает
   при отсутствии строки (`section == null`).
5. Проверь, что сохранение очищает кэш `siteChrome`.
6. Запусти `./mvnw test` и проверки из `SKILL.md`.

## Ожидаемый отчёт

1. Изменённые файлы.
2. Результат `./mvnw test`.
3. Проверка админки и endpoints.
4. Коммит.
