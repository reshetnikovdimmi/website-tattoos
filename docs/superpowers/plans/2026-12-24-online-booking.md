# Online Booking Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use subagent-driven-development (recommended) or executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Добавить полноценную онлайн-запись одного мастера: каталог услуг, рабочее расписание, генерацию свободных слотов, запись гостя/пользователя, отмену, админские статусы и уведомление о заявке.

**Architecture:** Три таблицы (`booking_service_item`, `work_schedule`, `booking`), сервисы каталога/расписания/записи и отдельный слой уведомлений. Слоты считаются на сервере из расписания и занятых интервалов; создание записи идёт в транзакции с pessimistic-lock строки расписания дня, чтобы два клиента не заняли один слот. Публичная страница `/booking`, личный кабинет `/lk/bookings`, админские fragment-вкладки.

**Tech Stack:** Java 17, Spring Boot 3.4.1, Spring MVC, Spring Data JPA, Thymeleaf, Liquibase, MySQL 8, H2 test profile, Maven Wrapper, существующий `EmailService`.

**Spec:** `docs/superpowers/specs/2026-12-24-online-booking.md`

## Global Constraints

- Java 17, Spring Boot 3.4.1; все команды через `./mvnw`.
- Новые таблицы и seed-данные — только Liquibase-миграциями; включать в `db.changelog-master.yaml` в конец.
- Текстовые поля: `@Lob` + `@Column(..., columnDefinition = "LONGTEXT")`; boolean/time/datetime — как в существующих сущностях.
- GET не должен создавать записи; `PENDING`-запись создаётся только `POST /booking`.
- Никаких inline `style`/`onclick`; действия — через `data-action`/существующий `forms.js` (`onsubmit="submitForm(event)"`), скрытие — `.is-hidden`.
- Время хранится и считается в `LocalDateTime`; зона `app.booking.zone` (по умолчанию `Asia/Omsk`), слот-шаг 30 минут, лид-тайм 120 минут, горизонт 60 дней.
- После изменения CSS/JS обновлять версии в `main.css`, `fragments/scripts.html`, `admin.html`.
- Писать тесты до реализации; каждая задача завершается зелёным таргетным тестом и коммитом.
- Не делать `git push` без явного разрешения.

## Review Focus

- Два параллельных `POST /booking` на один слот — второй получает `BOOKING_CONFLICT` (409/ошибка формы), в БД одна активная запись.
- Клиент отменяет чужую запись через `/lk/bookings/{id}/cancel` — должно быть `AccessDeniedException`/403, запись не меняется.
- Некорректные/прошедшие слоты и даты за горизонтом 60 дней отклоняются, даже если их подставили вручную в запрос.
- Отменённая запись освобождает слот, а `COMPLETED`/`CANCELLED` не блокируют новые записи.
- Переходы статусов: нельзя перевести `CANCELLED` в `CONFIRMED`, `PENDING` в `COMPLETED`; повторный тот же статус идемпотентен.

---

### Task 1: Схема БД, сущности, репозитории и seed

**Files:**
- Create: `src/main/resources/db/changelog/changeset/create-booking-tables.yaml`
- Create: `src/main/resources/db/changelog/changeset/seed-booking-defaults.sql` + `seed-booking-defaults.yaml`
- Modify: `src/main/resources/db/changelog/db.changelog-master.yaml`
- Create: `src/main/java/ru/tattoo/maxsim/model/BookingServiceItem.java`
- Create: `src/main/java/ru/tattoo/maxsim/model/WorkSchedule.java`
- Create: `src/main/java/ru/tattoo/maxsim/model/Booking.java`
- Create: `src/main/java/ru/tattoo/maxsim/model/BookingStatus.java`
- Create: `src/main/java/ru/tattoo/maxsim/repository/BookingServiceItemRepository.java`
- Create: `src/main/java/ru/tattoo/maxsim/repository/WorkScheduleRepository.java`
- Create: `src/main/java/ru/tattoo/maxsim/repository/BookingRepository.java`
- Test: `src/test/java/ru/tattoo/maxsim/repository/BookingPersistenceTest.java`

**Interfaces:**
- Produces:
  - `BookingServiceItem`: `Long id`, `String title`, `String description`, `int durationMinutes`, `Integer priceFrom`, `boolean active`, `int displayOrder`.
  - `WorkSchedule`: `Long id`, `Integer dayOfWeek` (1..7), `LocalTime startTime`, `LocalTime endTime`, `boolean active`.
  - `Booking`: `Long id`, `BookingServiceItem serviceItem`, `User user` (nullable), `String clientName`, `String clientPhone`, `String clientEmail`, `LocalDateTime startAt`, `LocalDateTime endAt`, `BookingStatus status`, `String comment`, `String adminComment`, `LocalDateTime createdAt`, `LocalDateTime updatedAt`.
  - `enum BookingStatus { PENDING, CONFIRMED, CANCELLED, COMPLETED }`.
  - `BookingServiceItemRepository`:
    `List<BookingServiceItem> findAllByActiveTrueOrderByDisplayOrderAscIdAsc()`,
    `List<BookingServiceItem> findAllByOrderByDisplayOrderAscIdAsc()`.
  - `WorkScheduleRepository`:
    `Optional<WorkSchedule> findByDayOfWeek(Integer dayOfWeek)`,
    `List<WorkSchedule> findAllByOrderByDayOfWeekAsc()`,
    `@Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select w from WorkSchedule w where w.dayOfWeek = :dayOfWeek") Optional<WorkSchedule> findForUpdate(@Param("dayOfWeek") int dayOfWeek)`.
  - `BookingRepository`:
    `boolean existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(LocalDateTime end, LocalDateTime start, Collection<BookingStatus> statuses)`,
    `List<Booking> findByUserIdOrderByStartAtDesc(Long userId)`,
    `List<Booking> findAllByOrderByStartAtDesc()`,
    `List<Booking> findByStatusOrderByStartAtDesc(BookingStatus status)`.

- [ ] **Step 1: Написать падающий `BookingPersistenceTest`**

```java
@DataJpaTest
@ActiveProfiles("test")
class BookingPersistenceTest {
    @Autowired BookingServiceItemRepository services;
    @Autowired WorkScheduleRepository schedules;
    @Autowired BookingRepository bookings;
    @Autowired UserRepository users;

    @Test
    void savesBookingAndDetectsOverlap() {
        BookingServiceItem item = services.saveAndFlush(new BookingServiceItem(null, "Сеанс", "Описание", 180, 5000, true, 0));
        WorkSchedule schedule = schedules.saveAndFlush(new WorkSchedule(null, 1, LocalTime.of(10, 0), LocalTime.of(20, 0), true));
        User user = users.save(new User(null, "booking-user", "secret", "USER", "book@test.ru", null, null, null, null, null));
        Booking booking = bookings.saveAndFlush(new Booking(null, item, user, "Иван", "+79000000000", "book@test.ru",
                LocalDateTime.of(2026, 12, 28, 10, 0), LocalDateTime.of(2026, 12, 28, 13, 0), BookingStatus.PENDING, null, null, null, null));

        assertThat(bookings.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(
                LocalDateTime.of(2026, 12, 28, 12, 0), LocalDateTime.of(2026, 12, 28, 9, 0),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))).isTrue();
        assertThat(schedules.findByDayOfWeek(1)).isPresent();
    }
}
```

- [ ] **Step 2: Запустить тест и убедиться в FAIL**

Run: `./mvnw -q -Dtest=BookingPersistenceTest test`  
Expected: FAIL / compilation error.

- [ ] **Step 3: Создать миграции, сущности и репозитории**

`create-booking-tables.yaml`:

- `booking_service_item`: `id` bigint autoIncrement PK; `title` varchar(255) not null; `description` longtext; `duration_minutes` int not null; `price_from` int; `active` boolean default true not null; `display_order` int default 0 not null.
- `work_schedule`: `id` bigint autoIncrement PK; `day_of_week` int not null unique; `start_time` time not null; `end_time` time not null; `active` boolean default true not null.
- `booking`: `id` bigint autoIncrement PK; `service_item_id` bigint not null; `user_id` bigint; `client_name` varchar(255) not null; `client_phone` varchar(50) not null; `client_email` varchar(255) not null; `start_at` datetime not null; `end_at` datetime not null; `status` varchar(20) not null; `comment` longtext; `admin_comment` longtext; `created_at`/`updated_at` timestamp; FK на `booking_service_item(id)` и `user(id)`; индексы `(start_at, end_at)`, `(user_id)`, `(status)`.
- `seed-booking-defaults.sql` (через `seed-booking-defaults.yaml`, с условиями `NOT EXISTS`):
  - услуги: «Консультация и эскиз» — 60 мин, «Тату-сеанс» — 180 мин;
  - расписание: Пн–Сб 10:00–20:00 active, Вс 10:00–18:00 inactive (выходной);
  - вставлять только если таблица пустая.

- [ ] **Step 4: Запустить тест**

Run: `./mvnw -q -Dtest=BookingPersistenceTest test`  
Expected: PASS.

- [ ] **Step 5: Проверить миграции на MySQL**

Запустить `./mvnw -q spring-boot:run -Dspring-boot.run.profiles=local`; в логе `create-booking-tables` и `seed-booking-defaults` успешно; `SHOW TABLES` содержит три таблицы; остановить процесс.

- [ ] **Step 6: Commit**

```bash
git add src/main/resources/db/changelog src/main/java/ru/tattoo/maxsim/model/Booking*.java src/main/java/ru/tattoo/maxsim/model/WorkSchedule.java src/main/java/ru/tattoo/maxsim/repository/Booking*.java src/main/java/ru/tattoo/maxsim/repository/WorkScheduleRepository.java src/test/java/ru/tattoo/maxsim/repository/BookingPersistenceTest.java
git commit -m "feat(booking): add booking schema, entities, repositories and defaults"
```

---

### Task 2: Расписание, каталог и расчёт слотов

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/config/TimeConfig.java` (`@Bean Clock clock()`)
- Create: `src/main/java/ru/tattoo/maxsim/model/DTO/BookingSlot.java` (`record BookingSlot(LocalDateTime start, LocalDateTime end)`)
- Create: `src/main/java/ru/tattoo/maxsim/service/interf/BookingCatalogService.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/impl/BookingCatalogServiceImpl.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/interf/BookingScheduleService.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/impl/BookingScheduleServiceImpl.java`
- Modify: `src/main/resources/application.properties`
- Test: `src/test/java/ru/tattoo/maxsim/service/BookingScheduleServiceTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/service/BookingCatalogServiceTest.java`

**Interfaces:**
- Consumes: Task 1 repositories; `ValidationException`.
- Produces:
  - `BookingCatalogService`:
    `List<BookingServiceItem> activeServices()`,
    `List<BookingServiceItem> allServices()`,
    `BookingServiceItem save(BookingServiceItem item)`,
    `void deactivate(long id)`.
  - `BookingScheduleService`:
    `List<BookingSlot> availableSlots(LocalDate date, long serviceItemId)`,
    `List<WorkSchedule> allSchedules()`,
    `WorkSchedule saveSchedule(int dayOfWeek, LocalTime startTime, LocalTime endTime, boolean active)`.
  - Properties:
    `app.booking.zone=Asia/Omsk`, `app.booking.slot-step-minutes=30`, `app.booking.min-lead-minutes=120`, `app.booking.days-ahead=60`.
  - `availableSlots`:
    - дата не раньше `LocalDate.now(clock)` и не дальше `days-ahead`;
    - услуга должна существовать и быть active;
    - расписание дня должно быть active;
    - старт от `startTime` с шагом 30 минут до `endTime - durationMinutes`;
    - отбрасывать `start < LocalDateTime.now(clock).plus(120 минут)` в зоне `app.booking.zone`;
    - отбрасывать пересечения с `PENDING`/`CONFIRMED` через `existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(end, start, ...)`.
  - `saveSchedule`: `1 <= dayOfWeek <= 7`, `startTime < endTime`, иначе `ValidationException`.

- [ ] **Step 1: Написать падающие тесты слотов**

```java
class BookingScheduleServiceTest {
    // Clock.fixed(2026-12-24T10:00 Asia/Omsk), mocks repositories
    @Test void generatesThirtyMinuteSlotsInsideWorkingDay() { ... assertThat(slots).extracting(BookingSlot::start).containsExactly(...); }
    @Test void skipsSlotsStartingWithinTwoHoursLeadTime() { ... }
    @Test void skipsOverlappingActiveBookings() { ... }
    @Test void ignoresCancelledAndCompletedBookings() { ... }
    @Test void returnsEmptyForInactiveDayOrUnknownService() { ... }
    @Test void rejectsDateOutsideHorizon() { ... }
}
class BookingCatalogServiceTest {
    @Test void deactivateKeepsItemInDatabase() { ... }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=BookingScheduleServiceTest,BookingCatalogServiceTest test`  
Expected: FAIL / compilation error.

- [ ] **Step 3: Реализовать `TimeConfig`, DTO, сервисы**

Добавить `Clock` bean; в тестах подменять `Clock` mock/fixed. Валидация услуг: `durationMinutes > 0`; `title` не пустой. `BookingCatalogServiceImpl` работает с репозиторием и `@Transactional`.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=BookingScheduleServiceTest,BookingCatalogServiceTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/config/TimeConfig.java src/main/java/ru/tattoo/maxsim/model/DTO/BookingSlot.java src/main/java/ru/tattoo/maxsim/service/Booking*.java src/main/java/ru/tattoo/maxsim/service/interf/Booking*.java src/main/resources/application.properties src/test/java/ru/tattoo/maxsim/service/BookingScheduleServiceTest.java src/test/java/ru/tattoo/maxsim/service/BookingCatalogServiceTest.java
git commit -m "feat(booking): add schedule slot calculation and service catalog"
```

---

### Task 3: Создание, отмена и статусы записей

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/model/BookingForm.java`
- Create: `src/main/java/ru/tattoo/maxsim/exceptions/BookingConflictException.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/interf/BookingService.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/impl/BookingServiceImpl.java`
- Create: `src/main/java/ru/tattoo/maxsim/service/BookingNotificationService.java`
- Test: `src/test/java/ru/tattoo/maxsim/service/BookingServiceTest.java`

**Interfaces:**
- Consumes: Task 1–2; `UserRepository.findByLogin`; `EmailService`, `EmailDetails`; `BookingScheduleService`.
- Produces:
  - `BookingForm`: `Long serviceItemId`, `LocalDate date` (`@DateTimeFormat(iso = ISO.DATE)`), `LocalTime startTime` (`@DateTimeFormat(pattern = "HH:mm")`), `String clientName`, `String clientPhone`, `String clientEmail`, `String comment` — с `@NotBlank`/`@Email`/`@NotNull`/`@Size`.
  - `BookingConflictException extends ApplicationException` (`HttpStatus.CONFLICT`, code `BOOKING_CONFLICT`).
  - `BookingService`:
    - `Booking create(BookingForm form, String loginOrNull)`
    - `List<Booking> findByUser(String login)`
    - `void cancelByUser(long bookingId, String login)`
    - `List<Booking> findForAdmin(BookingStatus statusOrNull)`
    - `Booking updateStatus(long bookingId, BookingStatus status, String adminComment)`
  - `BookingNotificationService.notifyNewBooking(Booking booking)` — best effort через `EmailService.sendSimpleMail`, исключение почты логируется и не ломает создание.
- Rules:
  - `create`: `@Transactional`; `findForUpdate(dayOfWeek)`; вычислить `start/end`; проверить `availableSlots`; повторно проверить пересечение; `user` из логина или `null`; сохранить `PENDING`; вызвать уведомление после сохранения.
  - `cancelByUser`: только владелец; статус `PENDING`/`CONFIRMED`; `startAt.isAfter(now)`; иначе `AccessDeniedException`/`ValidationException`.
  - `updateStatus`: загрузка или `EntityNotFoundException`; переходы: `PENDING→CONFIRMED|CANCELLED`, `CONFIRMED→COMPLETED|CANCELLED`; тот же статус — no-op; иначе `ValidationException`.
  - `findForAdmin(null)` → все по `startAt desc`.

- [ ] **Step 1: Написать падающие тесты сервиса**

```java
class BookingServiceTest {
    // Clock.fixed, mocks repositories, scheduleService, notificationService
    @Test void createsPendingBookingWithUserOrGuest() { ... }
    @Test void rejectsOverlappingSlotWithConflict() { ... assertThatThrownBy(...).isInstanceOf(BookingConflictException.class); }
    @Test void userCannotCancelSomeoneElsesBooking() { ... }
    @Test void cancelledBookingReleasesSlot() { ... }
    @Test void cannotCompletePendingBooking() { ... assertThatThrownBy(...).isInstanceOf(ValidationException.class); }
    @Test void completedBookingCannotBeConfirmedAgain() { ... }
    @Test void notificationFailureDoesNotRollbackBooking() { ... }
}
```

- [ ] **Step 2: Запустить тест и убедиться в FAIL**

Run: `./mvnw -q -Dtest=BookingServiceTest test`  
Expected: FAIL / compilation error.

- [ ] **Step 3: Реализовать форму, исключение, сервис и уведомления**

`BookingServiceImpl` использует `Clock` и зону из `app.booking.zone`; в `create` повторно валидирует, что слот входит в `availableSlots`; блокировка расписания — `findForUpdate`. `BookingNotificationService` формирует `EmailDetails` (имя, телефон, услуга, дата/время), вызывает `EmailService.sendSimpleMail`, ловит исключения.

- [ ] **Step 4: Запустить тест**

Run: `./mvnw -q -Dtest=BookingServiceTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/model/BookingForm.java src/main/java/ru/tattoo/maxsim/exceptions/BookingConflictException.java src/main/java/ru/tattoo/maxsim/service/Booking*.java src/main/java/ru/tattoo/maxsim/service/interf/BookingService.java src/test/java/ru/tattoo/maxsim/service/BookingServiceTest.java
git commit -m "feat(booking): add booking creation, cancellation and statuses"
```

---

### Task 4: Публичная страница `/booking`

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/controller/client/BookingController.java`
- Create: `src/main/resources/templates/booking.html`
- Create: `src/main/resources/static/css/pages/booking.css`
- Create: `src/main/resources/static/js/modules/booking.js`
- Modify: `src/main/resources/static/css/main.css` (`@import 'pages/booking.css?v=1';`)
- Modify: `src/main/resources/templates/fragments/scripts.html` (добавить `booking.js?v=1`; либо подключать только из `booking.html` после scripts)
- Modify: `src/main/java/ru/tattoo/maxsim/config/SecurityConfig.java` (в `permitAll`: `/booking`, `/booking/**`)
- Test: `src/test/java/ru/tattoo/maxsim/controller/client/BookingControllerTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/templates/BookingTemplateTest.java`

**Interfaces:**
- Consumes: Task 2–3 (`activeServices`, `availableSlots`, `BookingService`, `BookingForm`, `BookingConflictException`).
- Produces:
  - `GET /booking`: `booking`; model `bookingForm = new BookingForm()`, `services = catalogService.activeServices()`.
  - `GET /booking/slots?date=YYYY-MM-DD&serviceId=1`: `@ResponseBody List<BookingSlot>`, ошибки валидации → `ValidationException` (400).
  - `POST /booking`: `@Valid @ModelAttribute("bookingForm") BookingForm form, BindingResult bindingResult, Principal principal, Model model, RedirectAttributes redirect`; при ошибках — снова `booking` + услуги; `BookingConflictException` → `bindingResult.reject("booking.conflict", ex.getMessage())` и `booking`; успех → `redirect:/booking?success=1`.
  - `booking.js`: дата/услуга → `fetch('/booking/slots?date=...&serviceId=...')`, отрисовка `<option>` через `textContent`; при пустом списке — «Нет свободного времени».
  - В `booking.html` — `fragments/seo/head`, header, footer, scripts; форма с CSRF; гость вводит имя/телефон/email, авторизованный — поля предзаполнены (контроллер передаёт `currentUserName`/`currentUserEmail` из `Principal` или `UserService`).

- [ ] **Step 1: Написать падающие тесты**

```java
@WebMvcTest(BookingController.class)
class BookingControllerTest {
    @Test void publicUserCanOpenBookingPage() { ... get("/booking") ... status().isOk() ... view().name("booking"); }
    @Test void slotsEndpointReturnsJson() { ... get("/booking/slots").param("date","2026-12-28").param("serviceId","1") ... status().isOk() ... jsonPath("$[0].start").exists(); }
    @Test void invalidBookingShowsFormWithErrors() { ... post("/booking").with(csrf()).param("clientName","") ... status().isOk() ... model().attributeHasFieldErrors("bookingForm","clientName"); }
    @Test void conflictAddsFormError() { ... service throws BookingConflictException ... status().isOk() ... model().attributeHasErrors("bookingForm"); }
    @Test void successfulBookingRedirects() { ... post("/booking") valid ... status().is3xxRedirection() ... redirectedUrl("/booking?success=1"); }
}
class BookingTemplateTest {
    @Test void rendersServiceSelectDateAndSlots() { ... contains("name=\"serviceItemId\"", "name=\"date\"", "name=\"startTime\""); }
    @Test void conflictShowsMessage() { ... contains("уже занято"); }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=BookingControllerTest,BookingTemplateTest test`  
Expected: FAIL / compilation error.

- [ ] **Step 3: Реализовать контроллер, шаблон, CSS/JS и SecurityConfig**

Добавить `/booking`, `/booking/**` в `permitAll`; POST защищён CSRF. На странице — сообщение об успехе при `param.success`, пустое состояние при отсутствии услуг. Стили в тёмной теме; адаптив для мобильных.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=BookingControllerTest,BookingTemplateTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/controller/client/BookingController.java src/main/resources/templates/booking.html src/main/resources/static/css src/main/resources/static/js/modules/booking.js src/main/resources/templates/fragments/scripts.html src/main/java/ru/tattoo/maxsim/config/SecurityConfig.java src/test/java/ru/tattoo/maxsim/controller/client/BookingControllerTest.java src/test/java/ru/tattoo/maxsim/templates/BookingTemplateTest.java
git commit -m "feat(booking): add public booking page and slot picker"
```

---

### Task 5: «Мои записи» в личном кабинете

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/controller/client/LkBookingController.java`
- Create: `src/main/resources/templates/lk-bookings.html`
- Create: `src/main/resources/static/css/pages/lk-bookings.css`
- Modify: `src/main/resources/static/css/main.css`
- Modify: `src/main/resources/templates/lk.html` (кнопка «Мои записи» в `profile-actions`)
- Test: `src/test/java/ru/tattoo/maxsim/controller/client/LkBookingControllerTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/templates/LkBookingTemplateTest.java`

**Interfaces:**
- Consumes: `BookingService.findByUser`, `cancelByUser`, `Principal`.
- Produces:
  - `GET /lk/bookings` → `lk-bookings`; model `bookings = service.findByUser(principal.getName())`.
  - `POST /lk/bookings/{id}/cancel` → `cancelByUser(id, principal.getName())`, `redirect:/lk/bookings`.
  - Кнопка отмены только для `PENDING`/`CONFIRMED` и будущего времени; форма `th:action` + CSRF.
  - В `lk-bookings.html` — `fragments/header/header :: header`, footer, scripts; пустое состояние «У вас пока нет записей».

- [ ] **Step 1: Написать падающие тесты**

```java
@WebMvcTest(LkBookingController.class)
class LkBookingControllerTest {
    @Test void anonymousIsRedirectedToLogin() { ... }
    @Test void userSeesOwnBookings() { ... bookings = List.of(booking) ... model().attribute("bookings", bookings); }
    @Test void cancelCallsServiceAndRedirects() { ... post("/lk/bookings/5/cancel").with(csrf()) ... verify(bookingService).cancelByUser(5L, "client"); redirectedUrl("/lk/bookings"); }
}
class LkBookingTemplateTest {
    @Test void emptyStateIsShown() { ... contains("У вас пока нет записей"); }
    @Test void cancelButtonHiddenForCompleted() { ... doesNotContain("cancel"); }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=LkBookingControllerTest,LkBookingTemplateTest test`  
Expected: FAIL.

- [ ] **Step 3: Реализовать контроллер, шаблон, CSS и ссылку в ЛК**

Добавить `/lk/bookings` в навигацию; авторизация уже покрыта `anyRequest().authenticated()`.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=LkBookingControllerTest,LkBookingTemplateTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/controller/client/LkBookingController.java src/main/resources/templates/lk-bookings.html src/main/resources/templates/lk.html src/main/resources/static/css src/test/java/ru/tattoo/maxsim/controller/client/LkBookingControllerTest.java src/test/java/ru/tattoo/maxsim/templates/LkBookingTemplateTest.java
git commit -m "feat(booking): show and cancel bookings in personal cabinet"
```

---

### Task 6: Админка — заявки и статусы

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/controller/admin/BookingAdminController.java`
- Create: `src/main/resources/templates/fragment-admin/bookings.html`
- Create: `src/main/resources/static/css/pages/admin-booking.css`
- Modify: `src/main/resources/templates/admin.html` (вкладка «Записи» с `data-action="admin-fragment" href="/admin/bookings"`)
- Modify: `src/main/resources/static/css/main.css` (`@import 'pages/admin-booking.css?v=1';`)
- Test: `src/test/java/ru/tattoo/maxsim/controller/admin/BookingAdminControllerTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/templates/AdminBookingTemplateTest.java`

**Interfaces:**
- Consumes: `BookingService.findForAdmin`, `updateStatus`.
- Produces:
  - `GET /admin/bookings` (+ `?status=`) → `fragment-admin/bookings::bookings`; model `bookings`, `statuses = BookingStatus.values()`, `selectedStatus`.
  - `POST /admin/bookings/{id}/status` params `status`, `adminComment` → `updateStatus`; возвращает `fragment-admin/bookings::bookings` с обновлённым списком. Форма: `onsubmit="submitForm(event)"`, `data-fragment-name="bookings"`, `data-container-selector=".bookings-admin"`.
  - Шаблон: таблица/карточки записей (клиент, телефон, email, услуга, дата/время, статус, комментарий), select статуса, поле `adminComment`; пустое состояние «Заявок пока нет».
  - `/admin/**` защищён `ADMIN`; проверка прав — существующая конфигурация.

- [ ] **Step 1: Написать падающие тесты**

```java
class BookingAdminControllerTest {
    @Test void listsBookings() { ... ExtendedModelMap model ... assertThat(controller.bookings(null, model)).isEqualTo("fragment-admin/bookings::bookings"); }
    @Test void changesStatus() { ... postStatus(5L, BookingStatus.CONFIRMED, "Подтвердил") ... verify(bookingService).updateStatus(5L, BookingStatus.CONFIRMED, "Подтвердил"); }
}
class AdminBookingTemplateTest {
    @Test void rendersEmptyState() { ... contains("Заявок пока нет"); }
    @Test void rendersBookingRowAndStatusForm() { ... contains("book@test.ru", "PENDING"); }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=BookingAdminControllerTest,AdminBookingTemplateTest test`  
Expected: FAIL.

- [ ] **Step 3: Реализовать контроллер, шаблон, CSS и вкладку**

Сохранить единый вид админки; форма статуса возвращает fragment; после ошибки `ValidationException` `GlobalExceptionHandler` покажет ошибку.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=BookingAdminControllerTest,AdminBookingTemplateTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/controller/admin/BookingAdminController.java src/main/resources/templates/fragment-admin/bookings.html src/main/resources/templates/admin.html src/main/resources/static/css src/test/java/ru/tattoo/maxsim/controller/admin/BookingAdminControllerTest.java src/test/java/ru/tattoo/maxsim/templates/AdminBookingTemplateTest.java
git commit -m "feat(booking): add admin booking list and status changes"
```

---

### Task 7: Админка — услуги и расписание

**Files:**
- Create: `src/main/java/ru/tattoo/maxsim/controller/admin/BookingCatalogAdminController.java`
- Create: `src/main/java/ru/tattoo/maxsim/controller/admin/BookingScheduleAdminController.java`
- Create: `src/main/resources/templates/fragment-admin/booking-services.html`
- Create: `src/main/resources/templates/fragment-admin/schedule.html`
- Modify: `src/main/resources/templates/admin.html` (вкладки «Услуги», «Расписание»)
- Modify: `src/main/resources/static/css/pages/admin-booking.css`
- Test: `src/test/java/ru/tattoo/maxsim/controller/admin/BookingCatalogAdminControllerTest.java`
- Test: `src/test/java/ru/tattoo/maxsim/controller/admin/BookingScheduleAdminControllerTest.java`

**Interfaces:**
- Consumes: `BookingCatalogService`, `BookingScheduleService`.
- Produces:
  - `BookingCatalogAdminController` (`/admin/booking-services`):
    - `GET ""` → `fragment-admin/booking-services::services`; model `services = catalog.allServices()`, `serviceForm = new BookingServiceItem()`.
    - `POST "/save"` → принимает `@ModelAttribute BookingServiceItem`, сохраняет, возвращает fragment.
    - `POST "/{id}/delete"` → `catalog.deactivate(id)`, возвращает fragment.
  - `BookingScheduleAdminController` (`/admin/schedule`):
    - `GET ""` → `fragment-admin/schedule::schedule`; model `schedules = service.allSchedules()`.
    - `POST "/save"` params `dayOfWeek,startTime,endTime,active` → `service.saveSchedule(...)`, возвращает fragment.
  - Формы с `onsubmit="submitForm(event)"` и `data-fragment-name` / `data-container-selector`; расписание отображается 7 строками (Пн–Вс), каждая — отдельная форма.
  - Услуга с существующими записями не удаляется физически: `deactivate` ставит `active=false`.

- [ ] **Step 1: Написать падающие тесты**

```java
class BookingCatalogAdminControllerTest {
    @Test void listsServices() { ... }
    @Test void savesService() { ... verify(catalog).save(any()); }
    @Test void deleteDeactivatesInsteadOfHardDelete() { ... verify(catalog).deactivate(7L); }
}
class BookingScheduleAdminControllerTest {
    @Test void savesScheduleRow() { ... post dayOfWeek=1 startTime=10:00 endTime=20:00 active=true ... verify(scheduleService).saveSchedule(1, LocalTime.of(10,0), LocalTime.of(20,0), true); }
    @Test void rejectsInvalidTimeRange() { ... service throws ValidationException ... }
}
```

- [ ] **Step 2: Запустить тесты и убедиться в FAIL**

Run: `./mvnw -q -Dtest=BookingCatalogAdminControllerTest,BookingScheduleAdminControllerTest test`  
Expected: FAIL.

- [ ] **Step 3: Реализовать контроллеры, фрагменты и стили**

Не менять существующий `CRUDController`; это отдельные сценарии с нестандартными сущностями. Услуги/расписание доступны только ADMIN через `/admin/**`.

- [ ] **Step 4: Запустить тесты**

Run: `./mvnw -q -Dtest=BookingCatalogAdminControllerTest,BookingScheduleAdminControllerTest test`  
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/controller/admin/BookingCatalogAdminController.java src/main/java/ru/tattoo/maxsim/controller/admin/BookingScheduleAdminController.java src/main/resources/templates/fragment-admin/booking-services.html src/main/resources/templates/fragment-admin/schedule.html src/main/resources/templates/admin.html src/main/resources/static/css src/test/java/ru/tattoo/maxsim/controller/admin/BookingCatalogAdminControllerTest.java src/test/java/ru/tattoo/maxsim/controller/admin/BookingScheduleAdminControllerTest.java
git commit -m "feat(booking): add admin service catalog and work schedule"
```

---

### Task 8: Уведомления и документация

**Files:**
- Modify: `src/main/java/ru/tattoo/maxsim/service/BookingNotificationService.java` (реализация из Task 3, если ещё не подключена к `EmailService`)
- Create: `docs/booking.md`
- Modify: `docs/default-state.md` (seed-записи booking)
- Test: `src/test/java/ru/tattoo/maxsim/service/BookingNotificationServiceTest.java`
- Test: `./mvnw -q test`

**Interfaces:**
- Consumes: `EmailService.sendSimpleMail(EmailDetails)`, `Booking`.
- Produces:
  - `BookingNotificationService.notifyNewBooking(long bookingId)` (или принимает `Booking`) — загружает запись, формирует `EmailDetails` с именем, телефоном, email, услугой, датой/временем и комментарием; вызывает `EmailService.sendSimpleMail`; любые ошибки логирует, не выбрасывает наружу.
  - `docs/booking.md`: таблицы, URL, роли, параметры `app.booking.*`, как добавить услугу/расписание, как работает блокировка слота и статусы.

- [ ] **Step 1: Написать тест уведомления**

```java
class BookingNotificationServiceTest {
    @Test void sendsEmailDetailsToAdmin() { ... verify(emailService).sendSimpleMail(argThat(d -> d.getSubject().contains("запис"))); }
    @Test void emailFailureDoesNotThrow() { when(emailService.sendSimpleMail(any())).thenThrow(new RuntimeException("SMTP")); assertThatCode(() -> service.notifyNewBooking(booking)).doesNotThrowAnyException(); }
}
```

- [ ] **Step 2: Запустить тест и убедиться в FAIL**

Run: `./mvnw -q -Dtest=BookingNotificationServiceTest test`  
Expected: FAIL until implementation wired.

- [ ] **Step 3: Реализовать уведомление и документацию**

Проверить, что `BookingServiceImpl.create` вызывает `notifyNewBooking` после успешного `save`; если почта не настроена — запись всё равно создаётся. В `docs/booking.md` зафиксировать seed-услуги, расписание, лимиты и команды проверки.

- [ ] **Step 4: Запустить полный набор тестов**

Run: `./mvnw -q test`  
Expected: `failures=0 errors=0`; общее число тестов ≥ 292 + новые.

- [ ] **Step 5: Ручная проверка**

1. `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`.
2. Открыть `/booking` без логина, выбрать услугу/дату/слот, создать запись.
3. Проверить, что слот исчез из доступных; повторная запись на него невозможна.
4. Войти пользователем, создать запись, открыть `/lk/bookings`, отменить её.
5. Админом открыть `/admin/bookings`, `/admin/booking-services`, `/admin/schedule`; подтвердить запись; проверить статусы и занятость слотов.
6. Проверить миграции на MySQL и отсутствие ошибок Hibernate DDL.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/ru/tattoo/maxsim/service/BookingNotificationService.java docs/booking.md docs/default-state.md src/test/java/ru/tattoo/maxsim/service/BookingNotificationServiceTest.java
git commit -m "docs: document online booking and booking notifications"
```

---

## Self-Review

- **Spec coverage:** схема и seed (Task 1), слоты/расписание/каталог (Task 2), создание/отмена/статусы/блокировка (Task 3), публичная запись (Task 4), ЛК (Task 5), админские заявки (Task 6), услуги/расписание (Task 7), уведомления/документация (Task 8).
- **Type consistency:** `BookingSlot`, `BookingForm`, `BookingServiceItem`, `WorkSchedule`, `BookingStatus`, методы сервисов и репозиториев используются с одинаковыми именами/типами во всех задачах.
- **Review Focus tests:** гонка слота — `BookingServiceTest` (два вызова `create`/проверка `BookingConflictException`) + `BookingPersistenceTest`; чужая отмена — `BookingServiceTest` и `LkBookingControllerTest`; даты/слоты вне лимитов — `BookingScheduleServiceTest`; освобождение слота отменой — `BookingServiceTest`; статусы — `BookingServiceTest`.
