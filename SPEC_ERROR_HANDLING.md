# SPEC — единая обработка ошибок и исключений

## 1. Проблема

Сейчас ошибки обрабатываются в трёх несогласованных местах:

- `GlobalExceptionHandler` возвращает то фрагмент модалки, то полноценную HTML-страницу;
- `forms.js` при ошибке вставляет `xhr.responseText` прямо в `.modal-body`;
- `gallery.js`/`image.js`/`mail.js` делают то же самое;
- часть исключений (`DataIntegrityViolationException`, `AccessDeniedException`,
  `MethodArgumentNotValidException`, `MissingServletRequestParameterException`) не обработана;
- generic `Exception` для AJAX возвращает полную страницу `error`, которая попадает внутрь модалки;
- сообщения в `showModalMessage` вставлялись как HTML.

Итог: вместо понятной ошибки пользователь видит кусок HTML, белую страницу или пустую модалку.

## 2. Целевой контракт

### HTTP

- Ошибка всегда имеет правильный HTTP-статус (`400/403/404/409/413/415/500`).
- Для AJAX (`X-Requested-With: XMLHttpRequest`) тело — **HTML-фрагмент**:
  `fragments/modals/error :: error-body`.
- Для обычного запроса — полноценная страница (`error-400`, `error-404`, `error`).
- Фрагмент содержит:
  - `data-error-message` — безопасное сообщение;
  - `data-error-field` — ошибки полей;
  - `errorCode` — машинный код (`RESOURCE_NOT_FOUND`, `VALIDATION_FAILED`, ...).

### Исключения

`ApplicationException` — базовый класс с `HttpStatus`, `code`, `details`.
Наследники:
`ResourceNotFoundException`, `UserNotFoundException`, `ValidationException`,
`FileUploadException`, `FileDeletionException`, `BackupException`, `YandexDiskException`.

JPA `EntityNotFoundException` не является доменным исключением, но обрабатывается
централизованно как 404.

### Frontend

Один модуль `modules/error.js`:

```js
ErrorModal.show(xhr, fallbackMessage);
ErrorModal.showFragment(html, fallbackMessage);
```

Он:
- сначала читает `responseJSON.message`, затем `[data-error-message]`;
- никогда не вставляет сырой `responseText` в DOM;
- экранирует текст через `.text()`;
- показывает поля и код;
- не закрывает модалку автоматически.

`forms.js` обязан отправлять `X-Requested-With: XMLHttpRequest`.
`deleteImage`, `toggleFeatured`, mail/admin AJAX используют `ErrorModal.show`.

## 3. Матрица обработки

| Исключение / ситуация | Статус | Код |
|---|---:|---|
| `ApplicationException` | из исключения | из исключения |
| `EntityNotFoundException` | 404 | `ENTITY_NOT_FOUND` |
| `MethodArgumentNotValidException` / `BindException` | 400 | `VALIDATION_FAILED` |
| `ConstraintViolationException` | 400 | `VALIDATION_FAILED` |
| `MissingServletRequestParameterException` | 400 | `MISSING_PARAMETER` |
| `MethodArgumentTypeMismatchException` | 400 | `INVALID_PARAMETER` |
| `HttpMessageNotReadableException` | 400 | `INVALID_BODY` |
| `MaxUploadSizeExceededException` | 400 | `FILE_TOO_LARGE` |
| `DataIntegrityViolationException` | 409 | `DATA_INTEGRITY_VIOLATION` |
| `AccessDeniedException` | 403 | `ACCESS_DENIED` |
| `HttpRequestMethodNotSupportedException` | 405 | `METHOD_NOT_ALLOWED` |
| `HttpMediaTypeNotSupportedException` | 415 | `UNSUPPORTED_MEDIA_TYPE` |
| `NoResourceFoundException` | 404 | `RESOURCE_NOT_FOUND` |
| `MailException` | 400 | `MAIL_ERROR` |
| `Exception` | 500 | `INTERNAL_ERROR` |

## 4. Файлы

- `exceptions/ApplicationException.java`
- `exceptions/GlobalExceptionHandler.java`
- `templates/fragments/modals/error.html`
- `static/js/modules/error.js`
- `forms.js`, `gallery.js`, `image.js`, `mail.js`, `admin.js`

## 5. Проверки

```bash
grep -R "responseText" src/main/resources/static/js | grep -v error.js
# не должно быть вставок responseText в DOM

./mvnw -DskipTests compile
./mvnw -Dtest=GlobalExceptionHandlerTest test
```

MockMvc-тесты:
- AJAX 404 → fragment;
- обычный 404 → `error-404`;
- AJAX 400 validation → field errors;
- AJAX 500 → fragment, не полная страница;
- 409 integrity.

## 6. Риски

- Старые AJAX-вызовы без `X-Requested-With` получат полную страницу ошибки; их нужно перевести
  на `ErrorModal`/заголовок.
- `AccessDeniedException` может обрабатываться Spring Security до MVC; проверить `SecurityConfig`.
- Нельзя отдавать в UI stacktrace/текст SQL: для 5xx сообщение всегда общее.
