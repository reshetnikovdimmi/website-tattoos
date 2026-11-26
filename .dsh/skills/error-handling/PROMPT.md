# PROMPT — unified error handling

Read `SPEC_ERROR_HANDLING.md` and `.dsh/skills/error-handling/SKILL.md`.

## Goal

Make every service/controller exception appear as a readable modal for AJAX and as the
correct error page for normal requests. No raw `responseText` in DOM.

## Steps

1. Add/verify `ApplicationException` with status/code/details.
2. Rewrite `GlobalExceptionHandler`:
   - AJAX detection via `X-Requested-With`;
   - fragment for AJAX, page otherwise;
   - handlers for validation, bind, constraint, missing param, type mismatch,
     unreadable body, upload size, data integrity, access denied, method/media,
     no resource, mail, generic.
3. Add `fragments/modals/error.html` with `data-error-message`/`data-error-field`.
4. Add `modules/error.js`:
   - parse JSON/HTML/fragment;
   - fallback to status;
   - safe `.text()` rendering;
   - `ErrorModal.show` / `showFragment`.
5. Update `forms.js`, `gallery.js`, `image.js`, `mail.js`, `admin.js`:
   - send `X-Requested-With`;
   - remove `.html(responseText)`;
   - restore button state.
6. Add MockMvc tests for AJAX/full page/validation/generic.
7. Run compile/test and grep checks.

## Stop

After each step show diff, status, and test/grep output. Do not return stacktraces to UI.
