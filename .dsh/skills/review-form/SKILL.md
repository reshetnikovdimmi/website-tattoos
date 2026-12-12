---
name: review-form
description: Use when changing the public review form, the gallery image-picker modal, the review save flow, or the /reviews page in this project.
---

# Review Form

## Overview

Одна общая форма отзыва для `/reviews`. Изображение не загружается файлом, а
выбирается из галереи через Bootstrap-модалку. Сохранение — AJAX POST на `/reviews/import`.

## When to Use

- меняется форма отзыва или её CSS;
- меняется модалка выбора изображения;
- отзыв не сохраняется или после сохранения отдаёт 500;
- нужно добавить форму отзыва на новую страницу;
- сломалась пагинация модалки.

## Hard rules

1. Форма существует **только** в `fragments/reviews/review-form.html`.
2. На странице должна быть ровно одна модалка `fragments/modals/image-picker.html :: image-picker`.
3. Форма обязана иметь:
   - `data-fragment-name="fragment-reviews"`;
   - `data-container-selector=".fragment-reviews"`;
   - `th:object="${reviewsEntity}"`;
   - скрытый `_csrf`;
   - `#reviewImageName`.
4. CSRF:
   - meta `_csrf` в `<head>`;
   - hidden `_csrf` в форме;
   - `forms.js` отправляет `X-CSRF-TOKEN`.
5. `reviewPicker` обязан иметь `th:if="${gallery != null}"`.
6. Публичный `fragments/scripts.html` обязан подключать `modules/forms.js`; без него `submitForm` не определён и форма уходит обычным POST.
6. `ReviewsController.updateSection()` обязан добавлять `gallery`.
7. `ReviewsController.createEntity()` обязан:
   - проверить авторизацию;
   - взять пользователя из `Principal` и сохранять `user_id`;
   - вызвать `object.setId(null)`;
   - вернуть `reviews::fragment-reviews`.
8. Пагинация модалки:
   - endpoint возвращает `image-picker :: reviewPicker`;
   - JS делает `$('.review-picker').replaceWith(data)`.

## Quick reference

| Что | Где |
|---|---|
| Форма | `fragments/reviews/review-form.html` |
| Модалка | `fragments/modals/image-picker.html` |
| Открыть модалку | `showModals()` в `image.js` |
| Выбрать работу | `[data-review-image]` → `selectReviewImage()` |
| Сохранить | `POST /reviews/import` |
| Ответ | `reviews::fragment-reviews` |
| CSS формы | `static/css/pages/review-form.css` |
| CSS модалки | `static/css/components/modal.css` |

## Common mistakes

| Ошибка | Последствие |
|---|---|
| Нет `_csrf` в форме | POST отклоняется |
| Нет `gallery` в `updateSection` | 500 после успешного сохранения |
| Нет `id=null` | можно перезаписать чужой отзыв |
| `gallery.items` без null-check | 500 при рендере фрагмента |
| Ответ модалки вставляют в `.modal-img` | пагинация не работает |
| Дублируют форму на двух страницах | расхождения и двойные баги |

## Verification

```bash
./mvnw -Dtest=ReviewPickerTemplateTest,MapTemplateTest,FormMarkupTest test
```

Проверить вручную: открыть модалку, выбрать изображение, отправить отзыв, увидеть запись и превью.
