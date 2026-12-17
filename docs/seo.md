# SEO и индексация

## Где редактировать

Админка → **Настройки**:

- вкладка **Head** — SEO title/description страниц:
  - Главная;
  - Галерея;
  - Эскизы;
  - Блог;
  - Отзывы;
  - О мастере / About;
  - Контакты.
- вкладка **Sitemap / robots**:
  - включение `sitemap.xml`;
  - список путей;
  - содержимое `robots.txt`.

## Как хранится

Все настройки лежат в `setting_website`:

```text
section=home-title       title=... description=...
section=gallery-title    title=... description=...
...
section=sitemap          title=true/false description=/paths
section=robots           description=User-agent: ...
```

## Что отдаётся

- `/sitemap.xml` — XML, собранный из секции `sitemap`;
- `/robots.txt` — текст из секции `robots`;
- HTML-страницы — title/description/canonical/OG/Twitter/JSON-LD из `SeoMeta`.

## Приватные страницы

`/lk`, `/admin`, `/login`, `/registration`, `/error`, `/api/**` получают:

```html
<meta name="robots" content="noindex,nofollow">
```

canonical и JSON-LD для них не выводятся.

## Проверка

```bash
curl -s https://r1-tattoo.ru/sitemap.xml
curl -s https://r1-tattoo.ru/robots.txt
```

## Подводные камни

- После изменения SEO-текстов кэш `siteChrome` должен быть очищен.
- Формы SEO должны отправлять скрытые `id` и `section`.
- Не создавайте дубликаты секций в `setting_website`.
- XML-значения экранируются.
