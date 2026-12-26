# Онлайн-запись

## Назначение

Клиент выбирает услугу, дату и свободное время, оставляет контакты и создаёт заявку со статусом `PENDING`.
Администратор управляет услугами, расписанием и статусами заявок. Один мастер, часовой пояс `Asia/Omsk`.

## Страницы и адреса

| URL | Доступ | Назначение |
|---|---|---|
| `GET /booking` | публично | форма записи |
| `GET /booking/slots?date=YYYY-MM-DD&serviceId=1` | публично | JSON свободных слотов |
| `POST /booking` | публично | создание заявки, редирект на `/booking` |
| `GET /lk/bookings` | USER | HTML-фрагмент «Мои записи» для `.content-body` в `/lk` (вкладка `?tab=bookings`) |
| `POST /lk/bookings/{id}/cancel` | USER | отмена своей будущей записи, редирект на `/lk?tab=bookings` |
| `GET /lk/schedule` | USER | HTML-фрагмент недельного расписания в `/lk` (вкладка `?tab=schedule`) |
| `GET /admin/bookings` | ADMIN | fragment-вкладка заявок |
| `POST /admin/bookings/{id}/status` | ADMIN | смена статуса и комментарий |
| `GET /admin/booking-services`, `POST /save`, `POST /{id}/delete` | ADMIN | услуги (удаление — деактивация) |
| `GET /admin/schedule`, `POST /admin/schedule/save` | ADMIN | рабочее расписание |

## Модель данных

- `booking_service_item` — услуги: `title`, `description`, `duration_minutes`, `price_from`, `active`, `display_order`.
- `work_schedule` — расписание: `day_of_week` (1–7), `start_time`, `end_time`, `active`.
- `booking` — заявки: услуга, пользователь (nullable), контакты, `start_at`, `end_at`, статус, комментарии, даты.

Миграции: `create-booking-tables.yaml` и `seed-booking-defaults.yaml` (услуги «Консультация и эскиз» 60 мин, «Тату-сеанс» 180 мин; Пн–Сб 10:00–20:00, Вс выходной). Seed добавляется только в пустые таблицы.

## Слоты и защита от двойной записи

- Шаг слотов — `app.booking.slot-step-minutes=30`.
- Слот исключается, если начинается раньше `now + app.booking.min-lead-minutes=120`.
- Горизонт записи — `app.booking.days-ahead=60`.
- Занятые интервалы проверяются для статусов `PENDING` и `CONFIRMED`.
- Создание записи выполняется в транзакции с pessimistic-lock строки расписания дня.

## Статусы

```text
PENDING → CONFIRMED | CANCELLED
CONFIRMED → COMPLETED | CANCELLED
```

Повторный тот же статус идемпотентен. Отмена пользователем доступна для своей будущей записи в `PENDING`/`CONFIRMED`. Гость не может отменить запись онлайн. Уведомление о новой заявке отправляется администратору через существующий SMTP (best effort; ошибка почты не отменяет запись).

## Тексты и стили

- шаблоны: `booking.html`, `fragment-lk.html` (фрагменты `bookings-fragment`, `schedule-fragment`), `fragment-admin/bookings.html`, `fragment-admin/booking-services.html`, `fragment-admin/schedule.html`;
- стили: `static/css/pages/booking.css`, `static/css/pages/admin-booking.css`;
- JS выбора слотов: `static/js/modules/booking.js`.

## Проверка

```bash
./mvnw -q -Dtest=BookingPersistenceTest,BookingScheduleServiceTest,BookingCatalogServiceTest,BookingServiceTest test
./mvnw -q test
```
