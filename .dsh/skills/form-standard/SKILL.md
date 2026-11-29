# Form standard

## Contract

Every AJAX form:

```html
<form method="post"
      onsubmit="submitForm(event)"
      data-fragment-name="..."
      data-container-selector=".wrapper"
      class="app-form app-form--media|--text">
```

Add `enctype="multipart/form-data"` if the form contains `type="file"`.

`data-container-selector` targets the wrapper to replace, not the form itself.

## Variants

- media + text: `app-form--media`;
- image only: `app-form--media`;
- text only: `app-form--text`;
- contact: shared `fragments/contact/contact-form.html`, target `.contact-form__body`;
- comment: target `.fragment-commits`/`.reviews-fragment`/`.tattoos-reviews`.

## JS

- One handler: `submitForm(event)`; no second argument.
- No `data-form` duplicate submit handlers.
- Errors go through `ErrorModal.show`.
- Success: replace `data-container-selector` and show message.

## Non-AJAX

Login, registration, logout, pagination size forms are exempt. They use normal form
submission and do not need `submitForm`.

## Checks

```bash
./mvnw -Dtest=FormMarkupTest,ContactControllerTest test
```

`FormMarkupTest` fails if an AJAX form misses required attributes or upload enctype.
