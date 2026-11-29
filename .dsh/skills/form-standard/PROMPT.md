# PROMPT — unify forms

Read `SPEC_FORM_STANDARD.md`.

1. Classify each form:
   - media+text, media-only, text-only, contact, comment, non-AJAX.
2. For every AJAX form add:
   - `method="post"`;
   - `onsubmit="submitForm(event)"`;
   - `data-fragment-name`;
   - `data-container-selector` (wrapper, not form);
   - `class="app-form app-form--media|--text"`.
3. Add `enctype="multipart/form-data"` if a file input exists.
4. Contact form:
   - shared fragment;
   - controller returns `contact-form :: contact-form-form`;
   - failure throws `ValidationException`.
5. Update JS only if attributes/endpoints change; keep one `submitForm`.
6. Add `FormMarkupTest`; run compile/test.

## Stop

Show audit counts, changed files, test output. Do not add a second submit handler.
