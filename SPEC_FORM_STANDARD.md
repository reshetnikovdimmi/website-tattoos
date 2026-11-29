# SPEC — единый стандарт форм

## 1. Категории форм

| Тип | Примеры | Особенности |
|---|---|---|
| Медиа + текст | gallery, sketches, hero, blog, classes, price | `enctype`, file input, 1–3 поля |
| Только медиа | avatar, logo, breadcrumb, image-import | file input, нет текстовых полей |
| Только текст | category/footer/contact/review | без `enctype` |
| Обратная связь | `fragments/contact/contact-form.html` | общий фрагмент для home/contact |
| Комментарий к изображению | `fragment-lk`, `reviews`, `blog` | `data-container-selector` на wrapper |

Всего в проекте **39 AJAX-форм** в 9 шаблонах (после выноса общих карточек). Ещё 4 формы — не-AJAX (login,
registration, logout, pagination size); для них `submitForm` не требуется.

## 2. Обязательный контракт AJAX-формы

```html
<form method="post"
      enctype="multipart/form-data"          <!-- только если есть file -->
      onsubmit="submitForm(event)"
      data-fragment-name="galleryGridContainer"
      data-container-selector=".galleryFragment"
      class="app-form app-form--media gallery-form">
```

Обязательно:

- `method="post"`;
- `onsubmit="submitForm(event)"` — ровно один аргумент;
- `data-fragment-name`;
- `data-container-selector`;
- `class="app-form app-form--media|--text"`;
- `enctype="multipart/form-data"` для форм с `type="file"`.

`data-container-selector` указывает на **wrapper**, который нужно заменить, а не на саму форму.

## 3. Варианты

### Медиа + текст
- `app-form--media`;
- grid-поля;
- preview изображения;
- `enctype`.

### Только медиа
- тот же контракт;
- кнопка/поле файла;
- `app-form--media`.

### Только текст
- без `enctype`;
- `app-form--text`.

### Контактная форма
Общий фрагмент [contact-form.html](src/main/resources/templates/fragments/contact/contact-form.html):

```html
<form onsubmit="submitForm(event)"
      data-fragment-name="contact-form"
      data-container-selector=".contact-form__body">
```

Контроллер возвращает `contact-form :: contact-form-form`, а не `Index::contact-form`.
Ошибка отправки — `ValidationException` → модалка, не «успех».

### Комментарий
- `data-container-selector=".fragment-commits"` / `.reviews-fragment` / `.tattoos-reviews`;
- после ответа заменяется только этот wrapper.

## 4. JS

`submitForm(event)`:
1. проверяет `form` и `button`;
2. читает `data-fragment-name` и `data-container-selector`;
3. отправляет `FormData` с `X-Requested-With`;
4. успех → `showModalMessage`, замена контейнера;
5. ошибка → `ErrorModal.show`, кнопка восстанавливается.

Запрещено:
- `onsubmit="submitForm(event, '.selector')"` — второй аргумент не читается;
- `data-form="contact"` + отдельный submit-обработчик (двойная отправка);
- форма без `data-container-selector`, если ответ должен обновить DOM.

## 5. CSS

[form.css](src/main/resources/static/css/components/form.css):
- `.app-form`, `.app-form__grid`, `.app-form__field`, `.app-form__actions`;
- `app-form--media`/`app-form--text`;
- responsive grid;
- существующие варианты (`gallery-form`, `modern-form`) остаются как алиасы.

## 6. Аудит

- 39 AJAX-форм имеют все обязательные атрибуты.
- upload-формы получили `enctype`; общий media-card вынесен в отдельный фрагмент.
- Contact form переведена с `data-form` на `submitForm`.
- `sketches` форма использовала второй аргумент `submitForm(event, '.sketches-import')` — исправлено.
- `FormMarkupTest` проверяет контракт при каждом запуске.

## 7. Проверки

```bash
./mvnw -Dtest=FormMarkupTest,ContactControllerTest test
./mvnw -DskipTests compile
```

Ручное:
- contact на `/` и `/contact` — success/error;
- gallery/sketches upload;
- LK avatar/tattoo/review;
- admin image/text forms;
- комментарий к изображению.
