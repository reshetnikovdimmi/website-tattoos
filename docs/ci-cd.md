# CI/CD и инфраструктура деплоя

Документ описывает текущую схему сборки, деплоя и эксплуатации **website-tattoos**:
GitHub Actions на self-hosted runner, Docker Compose, Nginx, Cloudflare Tunnel,
Tailscale и вспомогательные сервисы.

## 1. Архитектура

```text
Пользователь
    │ HTTPS
    ▼
Cloudflare (DNS + TLS + CDN)
    │ зашифрованный туннель cloudflared
    ▼
Домашний сервер Ubuntu (192.168.1.85 / Tailscale 100.111.90.29)
    ├── Nginx :80
    │     ├── /uploads/ → /home/server/data/images/
    │     ├── /actuator → только localhost
    │     └── / → proxy http://127.0.0.1:8080
    ├── cloudflared (systemd)
    ├── GitHub Actions self-hosted runner
    ├── Docker
    │     ├── service (Spring Boot) 127.0.0.1:8080
    │     └── db (MySQL 8) 3307:3306
    ├── Netdata :19999 (локально / через Tailscale)
    └── Portainer :9000 (локально / через Tailscale)
```

Домен `r1-tattoo.ru` (и `www.r1-tattoo.ru`) направлен через Cloudflare Tunnel.
Входящие порты 80/443/22 на домашнем интернете провайдером закрыты, поэтому
публичный доступ идёт только через исходящее соединение `cloudflared`.

## 2. Компоненты сервера

| Компонент | Где | Назначение |
|---|---|---|
| Nginx | `/etc/nginx/sites-available/tattoos` | reverse proxy, раздача `/uploads/` |
| Docker / Compose | система | запуск `service` и `db` |
| Cloudflare Tunnel | `/etc/cloudflared/`, systemd `cloudflared.service` | HTTPS без открытых портов |
| Self-hosted runner | `/home/server/actions-runner` | выполнение GitHub Actions |
| Tailscale | система | SSH и доступ к панелям с любого устройства |
| Netdata | Docker, порт `19999` | мониторинг ресурсов сервера |
| Portainer | Docker, порт `9000` | управление контейнерами |

### Nginx

Nginx слушает порт 80 и проксирует приложение на `127.0.0.1:8080`.
TLS завершается на Cloudflare, поэтому Certbot на сервере не используется.

Пример конфигурации:

```nginx
server {
    listen 80;
    server_name r1-tattoo.ru www.r1-tattoo.ru;

    location /uploads/ {
        alias /home/server/data/images/;
        expires 30d;
        add_header Cache-Control "public, immutable";
    }

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_connect_timeout 60s;
        proxy_send_timeout 60s;
        proxy_read_timeout 60s;
    }

    location /actuator {
        allow 127.0.0.1;
        deny all;
        proxy_pass http://127.0.0.1:8080;
    }
}
```

Проверка и перезагрузка:

```bash
sudo nginx -t
sudo systemctl reload nginx
```

### Cloudflare Tunnel

Туннель `home-server` запущен как служба:

```bash
sudo systemctl status cloudflared
cloudflared tunnel info home-server
cloudflared tunnel list
```

Конфигурация обычно лежит в `/etc/cloudflared/config.yml`; файл credentials —
рядом или в `~/.cloudflared/`. DNS-записи `r1-tattoo.ru` и `www` — это CNAME на
`<TUNNEL_ID>.cfargotunnel.com` с включённым proxied-режимом Cloudflare.

DNS-серверы домена делегированы Cloudflare в панели Beget. Certbot не нужен:
сертификат для посетителей предоставляет Cloudflare.

### Docker Compose

Файл в корне репозитория: `docker-compose.yml`.

```bash
cd /home/server/website-tattoos
docker compose ps
docker compose logs -f service
docker compose logs -f db
```

Сервисы:

- `service` — Spring Boot, профиль `prod`, порт только `127.0.0.1:8080`;
- `db` — MySQL 8, данные в volume `mysql-data`, порт `3307:3306`.

`service` зависит от healthcheck `db` и сам имеет healthcheck:

```text
http://localhost:8080/actuator/health
```

Загруженные изображения хранятся на хосте:

```text
/home/server/data/images  →  /app/img/images
```

### Переменные окружения

Секреты не хранятся в Git. На сервере рядом с `docker-compose.yml` должен быть
файл `.env`:

```bash
chmod 600 /home/server/website-tattoos/.env
```

Используемые переменные:

```text
MYSQL_DATABASE
MYSQL_USER
MYSQL_PASSWORD
MYSQL_ROOT_PASSWORD
MAIL_USERNAME
MAIL_PASSWORD
BACKUP_ENCRYPTION_KEY
```

`docker compose` читает `.env` автоматически. Не коммитьте его в репозиторий.

## 3. CI/CD

### Workflow

| Файл | Триггер | Что делает |
|---|---|---|
| `.github/workflows/test.yml` | push/PR в `main`/`master` | очистка артефактов, checkout, тесты |
| `.github/workflows/deploy.yml` | push в `main`/`master` | очистка, checkout, тесты, сборка Docker-образа, деплой |

Оба workflow используют:

```yaml
runs-on: self-hosted
```

Runner установлен на самом сервере, поэтому ему не нужен входящий доступ из интернета.

### Тесты

Скрипт:

```text
.github/scripts/run-tests.sh
```

Он:

1. Проверяет `JAVA_HOME` и убирает устаревшее значение.
2. Если Java есть — запускает `./mvnw -B test`.
3. Если Java нет, но есть Docker — запускает Maven в контейнере
   `maven:3.9-eclipse-temurin-21-alpine`.
4. Если нет ни Java, ни Docker — завершается с ошибкой.

### Деплой

При push в `main`:

1. Runner очищает старые `target`, `uploads`, `uploads-local`, `backups`.
2. Выполняет `actions/checkout@v4`.
3. Запускает тесты.
4. Собирает локальный Docker-образ:

```bash
docker build -t website-tattoos:latest .
```

5. Копирует актуальный `docker-compose.yml` в `/home/server/website-tattoos/`.
6. Перезапускает контейнеры:

```bash
cd /home/server/website-tattoos
docker compose down || true
docker compose up -d --remove-orphans --pull=never
```

7. Удаляет старые образы старше 7 дней.
8. Перезагружает Nginx.

> Важно: текущий `deploy.yml` собирает образ **локально на сервере** и не пушит его
> в Docker Hub. Если понадобится деплой на другой сервер или хранение версий в
> реестре, нужно добавить `docker login` + `docker push` и поменять `image` в
> `docker-compose.yml` на адрес реестра.

### Требования к runner-пользователю

- доступ к Docker (`docker ps`, `docker build`, `docker compose`);
- право выполнять `sudo nginx -t && sudo systemctl reload nginx`;
- рабочий каталог runner с достаточным местом на диске;
- корректный `.env` в `/home/server/website-tattoos/`.

Если `sudo` для Nginx не настроен без пароля, шаг перезагрузки Nginx завершится
ошибкой, которая сейчас скрывается конструкцией `|| true`. После изменения
конфигурации Nginx проверяйте его вручную.

## 4. SSH и доступ к серверу

Прямой SSH по внешнему IP недоступен из-за блокировки входящих портов
провайдером. Используется Tailscale:

```bash
ssh server@100.111.90.29
```

Проверить статус:

```bash
tailscale status
```

Доступ к панелям через Tailscale:

```text
Netdata:  http://100.111.90.29:19999
Portainer: http://100.111.90.29:9000
```

## 5. Эксплуатация

### Проверка после деплоя

```bash
curl -s http://localhost:8080/actuator/health
curl -I http://localhost
curl -I https://r1-tattoo.ru
docker compose ps
```

### Логи

```bash
cd /home/server/website-tattoos
docker compose logs -f service
docker compose logs -f db
sudo journalctl -u cloudflared -f
sudo journalctl -u nginx -f
```

### Ручной перезапуск

```bash
cd /home/server/website-tattoos
docker compose restart service
sudo systemctl restart cloudflared
sudo systemctl reload nginx
```

### Бэкапы

Настройка резервного копирования описана в [backup.md](backup.md).
Каталог бэкапов на сервере:

```text
/home/server/backups
```

### Мониторинг

- **Netdata** — CPU, RAM, диск, сеть, Docker, MySQL:
  `http://192.168.1.85:19999` или `http://100.111.90.29:19999`.
- **Portainer** — контейнеры, логи, перезапуск:
  `http://192.168.1.85:9000` или `http://100.111.90.29:9000`.
- Внешний мониторинг доступности: UptimeRobot / аналог по HTTPS.

## 6. Типовые проблемы

| Симптом | Проверка | Решение |
|---|---|---|
| Pipeline не стартует | `sudo systemctl status actions.runner.*` | перезапустить runner |
| Тесты падают на runner | `docker ps`, `java -version` | проверить Docker/JDK; скрипт умеет запускать Maven в Docker |
| Деплой собирает старый образ | `docker images website-tattoos` | проверить, что push в `main` и deploy job прошёл |
| `502 Bad Gateway` | `curl -I http://localhost`, `docker compose ps` | проверить `service`, затем Nginx |
| Сайт не открывается снаружи | `sudo systemctl status cloudflared`, `cloudflared tunnel info home-server` | перезапустить `cloudflared` |
| Нет картинок | `ls /home/server/data/images` | проверить volume и права каталога |
| Ошибка переменных окружения | `cd /home/server/website-tattoos && docker compose config` | проверить `.env` и права `600` |
| Nginx не перезагрузился после деплоя | `sudo nginx -t` | исправить конфиг, настроить sudoers для runner |
| Мобильный интернет не открывает домен | проверить с VPN / другого DNS | подождать обновления DNS-кэша оператора |

## 7. Что не хранить в репозитории

- `.env` и реальные пароли;
- токены GitHub/Cloudflare/Яндекс.Диска;
- `cert.pem`, credentials-файлы туннеля;
- дампы БД и загруженные пользователями файлы.

## 8. Связанные документы

- [backup.md](backup.md) — резервное копирование;
- [caching.md](caching.md) — HTTP-кэширование и Cloudflare;
- [images.md](images.md) — загрузка и адаптивные варианты изображений;
- [seo.md](seo.md) — SEO и индексация.
