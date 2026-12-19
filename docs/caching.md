# Кэширование и Cloudflare

## Уровни кэша

| Уровень | Что кэширует | Настройка |
|---|---|---|
| Java/Caffeine | `SiteChrome` — контакты и настройки шапки/футера | `app.cache.site-chrome-ttl=PT5M` |
| Spring resource handler | `/static/**`, `/images/**`, `/css/**`, `/img/**` | `app.storage.cache-seconds` |
| Браузер/CDN | статические CSS/JS/картинки с версией или уникальным именем | `Cache-Control: public, max-age=...` |
| HTML/API | не кэшируется | `Cache-Control: no-store` |

`CacheHeadersFilter` ставит `no-store` для HTML/API, но не вмешивается в статические ресурсы.

## Проверка после деплоя

`site.ru` в примерах ниже — условное имя. Используйте реальный домен сайта
(его можно найти на сервере: `sudo nginx -T | grep server_name`).

```bash
DOMAIN='r1-tattoo.ru'

# HTML не должен кэшироваться
curl -I "https://${DOMAIN}/lk" | grep -i cache-control
# Cache-Control: no-store

# CSS должен быть публичным
curl -I "https://${DOMAIN}/static/css/main.css?v=40" \
  | grep -i -E 'cache-control|cf-cache-status'
```

Фактически на `r1-tattoo.ru` приложение отдаёт заголовки:

```text
GET /lk       → Cache-Control: no-store, cf-cache-status: DYNAMIC
GET /         → Cache-Control: no-store, cf-cache-status: DYNAMIC
GET /static/css/main.css?v=40 → Cache-Control: max-age=14400, cf-cache-status: HIT
```

`max-age=14400` (4 часа) задаёт правило Cloudflare для статики; приложение для production
настраивает 86400, но Cloudflare может переопределять TTL на edge. Это нормально, пока
используется версионирование `?v=...` при каждом изменении CSS/JS.

После изменения статики:

```bash
# поднять версию в шаблонах, задеплоить и проверить новый URL
curl -I "https://r1-tattoo.ru/static/css/main.css?v=41" \
  | grep -i -E 'cache-control|cf-cache-status'
```

Старый `?v=40` может оставаться в Cloudflare до 4 часов, новый `?v=41` должен прийти с `200`
и актуальным содержимым.

Если Cloudflare отдаёт старый CSS:

1. проверить, что в шаблоне изменён `?v=...`;
2. сделать purge URL в Cloudflare;
3. повторить запрос с `?v=новый`.

## Cloudflare cache rules

Кэшировать:

```text
/static/**
/css/**
/js/**
/img/**
/images/**
/fonts/**
```

Не кэшировать (Bypass):

```text
/lk**
/admin**
/login**
/registration**
/reviews**
/contact**
/actuator/**
```

HTML не должен отдаваться из edge-кэша: он зависит от сессии и актуальных данных из БД.

## Локально

В `application-dev.properties` и `application-local.properties` статика имеет `max-age=0`,
поэтому изменения сразу видны без purge. В production `app.storage.cache-seconds=86400`.
