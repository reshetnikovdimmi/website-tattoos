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
DOMAIN='your-real-domain.ru'

# HTML не должен кэшироваться
curl -I "https://${DOMAIN}/lk" | grep -i cache-control
# Cache-Control: no-store

# CSS должен быть публичным
curl -I "https://${DOMAIN}/static/css/main.css?v=40" \
  | grep -i -E 'cache-control|cf-cache-status'
```

Ожидаемо для CSS:

```text
Cache-Control: public, max-age=86400
cf-cache-status: HIT или MISS
```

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
