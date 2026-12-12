# SPEC: Отзывы, форма отзыва и выбор изображения

Статус: реализовано.

Документ описывает публичную форму отзыва на `/reviews`, модальное окно выбора
изображения из галереи и контракт сохранения отзыва.

## 1. Пользовательский сценарий

1. Пользователь открывает `/reviews`.
2. Нажимает на превью изображения в форме отзыва.
3. Открывается модальное окно `#infoModal` с работами из галереи.
4. В модалке можно:
   - листать страницы галереи;
   - менять количество изображений на странице;
   - выбрать изображение кликом.
5. После выбора:
   - модалка закрывается;
   - в форме появляется превью выбранной работы;
   - в скрытое поле `imageName` записывается имя файла.
6. Пользователь вводит текст отзыва.
7. Нажимает «Отправить отзыв».
8. Форма отправляется AJAX-запросом на `POST /reviews/import`.
9. Сервер сохраняет отзыв и возвращает HTML-фрагмент.
10. AJAX заменяет `.fragment-reviews` и показывает сообщение об успехе.

Отзыв может оставить только авторизованный пользователь. Для неавторизованного вместо кнопки
отправки показывается ссылка на `/login`.

## 2. Общая форма

Форма обязана быть одним общим фрагментом:

`src/main/resources/templates/fragments/reviews/review-form.html`

Фрагмент:

```html
<div class="review-form" th:fragment="review-form">
```

Подключение:

- `/reviews` — внутри `.fragment-reviews`.

На `/contact` форма отзывов не выводится: там остаются карта и контактная форма.

Нельзя дублировать разметку формы в двух шаблонах.

### Контракт формы

```html
<form onsubmit="submitForm(event)"
      enctype="multipart/form-data"
      data-fragment-name="fragment-reviews"
      data-container-selector=".fragment-reviews"
      th:object="${reviewsEntity}"
      action="/reviews/import"
      method="post">
```

Обязательные элементы:

| Элемент | Назначение |
|---|---|
| `#reviewImage` | превью выбранного изображения |
| `#reviewPlaceholder` | заглушка «Выбрать изображение» |
| `#reviewImageName` | скрытое поле `name="imageName"` |
| `textarea[name=comment]` | текст отзыва |
| `_csrf` | скрытое поле CSRF |

Превью и заглушка взаимоисключающие: при выборе изображения превью показывается, заглушка скрывается.

## 3. CSRF

Страница отзывов и страница контактов обязаны содержать в `<head>`:

```html
<meta name="_csrf" th:content="${_csrf?.token}" />
<meta name="_csrf_header" th:content="${_csrf?.headerName}" />
```

Форма обязана содержать скрытое поле:

```html
<input type="hidden"
       th:name="${_csrf.parameterName}"
       th:value="${_csrf.token}">
```

`forms.js` отправляет токен в заголовке `X-CSRF-TOKEN`. Без этого POST отзыва отклоняется,
а отзыв не сохраняется.

## 4. Модальное окно

Модалка: `src/main/resources/templates/fragments/modals/image-picker.html`

Фрагмент страницы: `image-picker`; фрагмент для AJAX-пагинации: `reviewPicker`.

Требования:

- id — `infoModal`;
- открывается функцией `showModals()` из `image.js`;
- `data-backdrop="static"`;
- кнопка закрытия — Bootstrap 4 `data-dismiss="modal"`;
- карточки изображений — `button[data-review-image="<imageName>"]`;
- сетка — `.review-picker__grid`;
- пагинация — `[data-review-page]` и `[data-review-size]`;
- модалка не должна быть обязательной для страницы без галереи.

### Защита от null

Фрагмент `reviewPicker` обязан иметь проверку:

```html
th:if="${gallery != null}"
```

Причина: Thymeleaf может обрабатывать модалку при рендере фрагмента отзывов, где `gallery`
не передан. Это уже приводило к 500 после успешного сохранения отзыва.

### Выбор изображения

JS-контракт:

```text
click [data-review-image]
  -> selectReviewImage(imageName)
  -> #reviewImage.src = /images/<imageName>
  -> #reviewImageName.value = imageName
  -> #infoModal.modal('hide')
```

### Пагинация модалки

Запрос:

```text
GET /gallery/reviews/{page}/{size}
```

Ответ — только фрагмент `reviewPicker`, не целая страница и не целая модалка.

JS заменяет:

```javascript
$('.review-picker').replaceWith(data);
```

Нельзя вставлять ответ в `.modal-img`: такого контейнера больше нет.

## 5. Сохранение отзыва

Контроллер: `src/main/java/ru/tattoo/maxsim/controller/client/ReviewsController.java`

Порядок:

1. Проверить, что пользователь авторизован.
2. Брать владельца отзыва из `Principal`, не из формы.
3. Сбросить `object.setId(null)` — нельзя перезаписывать чужой отзыв.
4. `reviewService.create(object)`.
5. `updateSection(model)` должен добавить:
   - `reviewsEntity`;
   - `reviews`;
   - `gallery`.
6. Вернуть `reviews::fragment-reviews`.

`ReviewService.create()` устанавливает `user` (по `user_id`), `date` и сохраняет `imageName`, пришедший из формы.

`gallery` в `updateSection` обязателен, даже если форма не показывает модалку: Thymeleaf
рендерит шаблон `reviews` и модалку, а без `gallery` падает на `gallery.items`.

## 6. Ошибки, которые уже были

| Симптом | Причина | Исправление |
|---|---|---|
| 500 на `/reviews/import` | нет CSRF | meta + hidden `_csrf` |
| 500 после успешного insert | `gallery == null` при рендере `reviews` | добавить `gallery` в `updateSection`; `th:if="${gallery != null}"` |
| пользователь может перезаписать чужой отзыв | `id` из формы | `object.setId(null)` |
| пагинация модалки ничего не меняет | ответ вставлялся в `.modal-img` | `replaceWith` в `.review-picker` |
| модалка не открывается | не было `showModals()` | функция в `image.js` |
| форма уходит обычным POST | в `fragments/scripts.html` не подключён `forms.js` | подключить `forms.js` до `main.js` |

## 7. CSS и кэш

| Файл | Назначение |
|---|---|
| `static/css/pages/review-form.css` | карточка формы, сетка, превью, кнопка |
| `static/css/components/modal.css` | `.review-picker__*` |

Кэш на момент спецификации:

- `main.css(v=39)`;
- `review-form.css?v=2`;
- `modal.css?v=4`;
- `image.js(v=2)`, `gallery.js(v=2)`.

При изменении ассетов:

1. поднять `?v=` у изменённого ассета;
2. поднять `main.css(v=N)` во всех шаблонах;
3. проверить импорт в `main.css`.

## 8. Обязательные проверки

```bash
./mvnw -Dtest=ReviewPickerTemplateTest,MapTemplateTest,FormMarkupTest test
```

Ручная проверка:

1. `/reviews` — открыть модалку, выбрать изображение, проверить превью и `imageName`.
2. Отправить отзыв под авторизованным пользователем.
3. Убедиться, что:
   - записи появилась в БД;
   - ответ 200;
   - нет 500;
   - новый отзыв виден в списке;
   - выбранное изображение отображается.
4. Проверить, что без `gallery` шаблон не падает (есть тест).

## 9. Границы

Не входит в эту спеку:

- загрузка нового файла с компьютера;
- модерация отзывов;
- ответы администратора;
- редактирование текста существующего отзыва пользователем;
- серверная валидация длины комментария.

## 10. Рейтинг

Рейтинг реализован отдельной задачей `SPEC_REVIEW_RATING.md`: поле `ReviewsUser.rating`,
Liquibase-миграция, валидация `1..5`, отображение в ЛК и слайдере `/about-me`.
