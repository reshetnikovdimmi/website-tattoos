---
name: seo-admin
description: Use when changing SEO metadata, sitemap.xml, robots.txt or the SEO settings in the admin panel — keep all page metadata and indexing settings in SettingWebsite, one SeoController and one shared head fragment.
---

# SEO и индексация (правила проекта)

## Overview

SEO-данные страниц и настройки индексации хранятся в `setting_website`.
Отдельная таблица `seo_settings` не используется.

## Hard rules

1. **Автообнаружение путей** — `SeoPathRegistry` строит списки из Spring MVC маппингов;
   не хардкодьте новые публичные страницы в шаблоне.
2. **Одно хранилище** — `SettingWebsite`, секции:
   `home-title`, `gallery-title`, `sketchers-title`, `blog-title`, `reviews-title`,
   `about-title`, `contact-title`, `sitemap`, `robots`.
3. **Один контроллер индексации** — `SeoController`:
   - `GET /sitemap.xml`;
   - `GET /robots.txt`;
   - `POST /admin/seo/sitemap`;
   - `POST /admin/seo/robots`.
   Не добавлять отдельные `SitemapController`/`SeoAdminController`.
4. **Один SEO-объект страницы** — `SeoMeta.from(path, chrome, baseUrl)`.
   Он отвечает за title/description/canonical/OG/Twitter/JSON-LD/robots.
5. **Один head-фрагмент** — `templates/fragments/seo/head.html`.
6. **SEO-карточки** в `fragment-admin/settings.html` внутри `description-grid`.
   About и Контакты — там же. Sitemap и robots — отдельная вкладка `Sitemap / robots`; инструкция по добавлению в поисковики
   открывается в модальном окне `fragments/modals/seo-instruction.html`.
7. **Формы SEO** должны отправлять скрытые `id` и `section`, иначе создаются дубликаты.
8. **Чекбоксы индексации** — Sitemap/robots используют чекбоксы по путям из `SeoPathRegistry`;
   не возвращать ручные textarea со списком путей.
9. **Приватные страницы** — `noindex,nofollow`, без canonical и JSON-LD.
10. **XML экранировать** (`HtmlUtils.htmlEscape`), не собирать XML из непроверенных строк.
11. После изменения `SettingWebsite` очищать кэш `siteChrome`.

## Проверка

```bash
./mvnw test
grep -R "seo_settings\\|SeoSettingsRepository\\|SitemapController\\|XmlUrlSet" src/main src/test
curl -s https://r1-tattoo.ru/sitemap.xml
curl -s https://r1-tattoo.ru/robots.txt
```

В админке проверить:

```text
Настройки → Head → карточки SEO (включая About/Контакты)
Настройки → Sitemap / robots → сохранение Sitemap и robots.txt
```
