# Error Handling (project rules)

## Use when

Fixing AJAX form errors, exceptions in services/controllers, modal error messages,
or unifying error statuses/fragments.

## Contract

1. **Status + fragment/page**
   - AJAX (`X-Requested-With: XMLHttpRequest`) → `fragments/modals/error :: error-body`
     with the real HTTP status.
   - Normal request → `error-400` / `error-404` / `error`.
   - Never return a full HTML page for an AJAX form.

2. **ApplicationException**
   - Carry `HttpStatus`, machine `code`, user-safe message and optional field details.
   - Domain code throws it; controllers do not catch it manually.

3. **Error fragment**
   - `[data-error-message]`, `[data-error-field]`, `errorCode`.
   - No raw stacktrace/SQL/tech details for 5xx.

4. **ErrorModal**
   - One JS helper: `ErrorModal.show(xhr, fallback)`, `showFragment(html, fallback)`.
   - Parse `responseJSON.message` or `[data-error-message]`; fallback to status.
   - Build DOM with `.text()`; never `.html(xhr.responseText)`.
   - `forms.js` sends `X-Requested-With: XMLHttpRequest`.

5. **No silent catches**
   - Restore button/disabled state in `complete`/`finally`.
   - Log client error, show user-safe message.
   - No `alert()` for AJAX if modal exists.

## Required handlers

EntityNotFound, validation/bind/constraint, missing/type-mismatch parameter,
unreadable body, max upload, data integrity, access denied, method/media type,
no resource, application exceptions, MailException, generic Exception.

## Verification

```bash
grep -R "responseText" src/main/resources/static/js | grep -v error.js
grep -R "X-Requested-With" src/main/resources/static/js/modules
./mvnw -Dtest=GlobalExceptionHandlerTest test
```

MockMvc: AJAX 404 fragment; normal 404 page; validation fields; AJAX 500 fragment.
