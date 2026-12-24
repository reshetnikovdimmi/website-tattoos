# Полноценная онлайн-запись — дизайн

## Цель

Клиент выбирает услугу, дату и свободное время, оставляет контакты и получает заявку на запись.
Администратор управляет услугами, рабочими часами и статусами записей; занятые слоты не пересекаются.

## Решения

- Один мастер (студия R1-TATTOO). Выбор мастера не добавляется.
- Услуги (`booking_service_item`) и рабочие часы (`work_schedule`) редактируются в админке.
- Записаться может и авторизованный клиент, и гость. Гость указывает имя, телефон, email.
- Авторизованный клиент видит свои записи в `/lk/bookings` и может отменить запись до начала.
- Гость не может отменить запись онлайн; для этого он связывается со студией. Запись администратора доступна только через админку.
- Онлайн-оплаты нет; после создания запись имеет статус `PENDING`, администратор переводит её в `CONFIRMED`, `COMPLETED` или `CANCELLED`.
- Слоты: шаг 30 минут, длительность слота = длительность услуги. Запись возможна не раньше чем через 120 минут от текущего времени и не дальше 60 дней вперёд.
- Часовой пояс — `Asia/Omsk`; он вынесен в настройку `app.booking.zone` (по умолчанию `Asia/Omsk`).
- Защита от двойной записи: в транзакции блокируется строка расписания на нужный день (`SELECT ... FOR UPDATE`), затем проверяется пересечение с активными записями.
- Уведомление о новой заявке отправляется администратору через существующий `EmailService` (best effort; ошибка почты не отменяет запись).
- Начальные услуги и расписание создаются Liquibase-миграцией, только если соответствующие таблицы пусты.

## Модель данных

### `booking_service_item`

| Поле | Тип | Примечание |
|---|---|---|
| `id` | bigint PK auto_increment | |
| `title` | varchar(255) | название услуги |
| `description` | longtext | описание |
| `duration_minutes` | int | длительность, > 0 |
| `price_from` | int nullable | цена «от», необязательно |
| `active` | boolean default true | показывать на сайте |
| `display_order` | int default 0 | сортировка |

### `work_schedule`

| Поле | Тип | Примечание |
|---|---|---|
| `id` | bigint PK auto_increment | |
| `day_of_week` | int unique | 1 = понедельник … 7 = воскресенье |
| `start_time` | time | начало рабочего дня |
| `end_time` | time | конец рабочего дня |
| `active` | boolean default true | рабочий ли день |

### `booking`

| Поле | Тип | Примечание |
|---|---|---|
| `id` | bigint PK auto_increment | |
| `service_item_id` | bigint FK `booking_service_item(id)` | |
| `user_id` | bigint nullable FK `user(id)` | гость = null |
| `client_name` | varchar(255) | |
| `client_phone` | varchar(50) | |
| `client_email` | varchar(255) | |
| `start_at` | datetime | начало |
| `end_at` | datetime | конец |
| `status` | varchar(20) | `PENDING`, `CONFIRMED`, `CANCELLED`, `COMPLETED` |
| `comment` | longtext nullable | пожелания клиента |
| `admin_comment` | longtext nullable | комментарий администратора |
| `created_at` | timestamp | |
| `updated_at` | timestamp | |

Индексы: `booking(start_at, end_at)`, `booking(user_id)`, `booking(status)`.

## Слоты и пересечения

- `availableSlots(date, serviceItemId)`:
  - берёт активное расписание дня недели;
  - строит старты с шагом 30 минут от `start_time` до `end_time - duration`;
  - исключает слоты, где `start < now + 120 минут`;
  - исключает слоты, пересекающиеся с записями в статусах `PENDING` и `CONFIRMED`;
  - возвращает `List<BookingSlot>` с `start`/`end`.
- `create(...)`:
  - валидирует форму (имя, телефон, email, услуга, дата/время);
  - блокирует расписание дня;
  - повторно проверяет слот (он должен быть в доступных);
  - сохраняет запись `PENDING`;
  - при пересечении выбрасывает `BookingConflictException` (HTTP 409/ошибка формы).
- Отмена пользователем разрешена только для своей записи в статусе `PENDING`/`CONFIRMED` и только если `startAt` в будущем.
- Изменение статуса администратором допустимо только по разрешённым переходам: `PENDING → CONFIRMED/CANCELLED`, `CONFIRMED → COMPLETED/CANCELLED`; повторный переход в тот же статус идемпотентен.

## HTTP-контракты

### Публичные

- `GET /booking` — форма записи: активные услуги, календарь/дата, слоты.
- `GET /booking/slots?date=YYYY-MM-DD&serviceId=...` — JSON `[{ "start": "...", "end": "..." }]`; доступен без логина.
- `POST /booking` — создание записи; при успехе redirect `/booking?success=1`; при ошибке — та же страница с ошибками.
- `/booking/**` добавлен в `permitAll` в `SecurityConfig`.

### Личный кабинет

- `GET /lk/bookings` — страница «Мои записи» (только авторизованные).
- `POST /lk/bookings/{id}/cancel` — отмена своей записи; redirect на `/lk/bookings`.

### Админка

- `GET /admin/bookings` — список заявок с фильтром по статусу (fragment-вкладка `/admin`).
- `POST /admin/bookings/{id}/status` — смена статуса и комментарий; возвращает обновлённый fragment.
- `GET /admin/booking-services` — список услуг (fragment-вкладка).
- `POST /admin/booking-services/save` — создание/редактирование услуги; возвращает fragment.
- `POST /admin/booking-services/{id}/delete` — удаление/деактивация услуги (если есть записи — только `active=false`).
- `GET /admin/schedule` — расписание (fragment-вкладка).
- `POST /admin/schedule/save` — сохранение рабочих часов дня; возвращает fragment.

## UI

- `/booking`: выбор услуги, даты, загрузка слотов через fetch, форма контактов, сообщение об успехе.
- `/lk/bookings`: список записей пользователя, статус, кнопка отмены для будущих.
- Админка: три новых пункта в навигации `/admin` — «Записи», «Услуги», «Расписание».
- CSS: `pages/booking.css`, `pages/admin-booking.css`; JS: `modules/booking.js`, обновление `main.css` и `fragments/scripts.html`.

## Тестирование

- `BookingScheduleServiceTest`: генерация слотов, шаг 30 минут, лимит 120 минут/60 дней, выход за рабочие часы, нерабочий день, исключение занятых слотов.
- `BookingServiceTest`: создание записи гостем/пользователем, отказ при пересечении, отмена своей/чужой записи, статусные переходы, блокировка закрытого дня.
- `BookingControllerTest`: публичная форма, `/booking/slots`, создание, ошибки валидации, редирект.
- `LkBookingControllerTest`: только свои записи, отмена.
- `BookingAdminControllerTest`: список, смена статуса, услуги, расписание.
- `BookingTemplateTest`: форма, слоты, пустые состояния, админские вкладки.
- Миграции проверяются запуском приложения на чистой/восстановленной БД; полный `./mvnw test`.
