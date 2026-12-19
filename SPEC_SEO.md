# SPEC — SEO и управление индексацией

## 1. Цель

Управлять SEO-данными страниц, `sitemap.xml` и `robots.txt` из админки без отдельной
инфраструктуры и без дублирования таблиц настроек.

## 2. Хранение

Все данные лежат в существующей `setting_website`:

| section | title | description |
|---|---|---|
| `home-title` | SEO title главной | description |
| `gallery-title` | SEO title галереи | description |
| `sketchers-title` | SEO title эскизов | description |
| `blog-title` | SEO title блога | description |
| `reviews-title` | SEO title отзывов | description |
| `about-title` | SEO title «О мастере» | description |
| `contact-title` | SEO title контактов | description |
| `sitemap` | `true` / `false` | пути sitemap, по одному в строке |
| `robots` | `robots` | содержимое `robots.txt` |

Отдельной таблицы `seo_settings` нет. Если она существовала в старой версии,
миграция `migrate-seo-settings-to-setting-website.yaml` переносит значения и удаляет её.

## 3. Код

- `SeoMeta` — собирает title/description/canonical/OG/Twitter/JSON-LD/robots для HTML-страницы.
- `SeoPathRegistry` — автоматически находит публичные GET-страницы и служебные пути для чекбоксов.
- `SeoController` — `/sitemap.xml`, `/robots.txt`, а также
  `POST /admin/seo/sitemap` и `POST /admin/seo/robots`.
- `SeoSettingsService` — читает/обновляет строки `sitemap` и `robots` в `setting_website`.
- `SettingWebsiteController` — передаёт `seoSettings` в шаблон настроек.
- `fragments/seo/head.html` — выводит SEO-теги.
- `fragment-admin/settings.html` — карточки SEO и отдельная вкладка `Sitemap / robots`.

## 4. Маршруты

```text
GET  /sitemap.xml
GET  /robots.txt
POST /admin/seo/sitemap
POST /admin/seo/robots
```

Sitemap отключается значением `sitemap=false`; при отключении отдаётся пустой `<urlset>`.

## 5. Админка

- Вкладка **Head**: карточки `Главная`, `Галерея`, `Эскизы`, `Блог`, `Отзывы`,
  `О мастере / About`, `Контакты`.
- Вкладка **Sitemap / robots**: включение sitemap, список путей, содержимое robots.txt.

Формы SEO используют существующий endpoint `/admin/setting/import` и скрытые поля
`id`, `section`, чтобы обновлять запись, а не создавать дубликат.

На вкладке `Sitemap / robots` есть кнопка **«Как добавить в Яндекс и Google»**, открывающая
модальное окно `fragments/modals/seo-instruction :: seo-instruction`.

## 6. Безопасность

- `/sitemap.xml` и `/robots.txt` — публичные.
- `/admin/seo/**` — только ADMIN.
- canonical и JSON-LD не выводятся для `/admin`, `/lk`, `/login`, `/registration`,
  `/error`, `/api/**`.
- XML-значения экранируются через `HtmlUtils.htmlEscape`.

## 7. Проверка

```bash
./mvnw test
curl -s https://r1-tattoo.ru/sitemap.xml
curl -s https://r1-tattoo.ru/robots.txt
```

В админке: `Настройки → Head` и `Настройки → Sitemap / robots`.
