# PROMPT: Доработка формы отзывов и выбора изображения

Ты работаешь в Spring Boot + Thymeleaf проекте `website-tattoos`.

## Задача

Привести форму отзывов на `/reviews` и `/contact` к контракту:

- форма открывается на обеих страницах;
- при клике на превью открывается модальное окно с работами из галереи;
- при выборе работы она показывается в форме и сохраняется вместе с отзывом;
- отзыв сохраняется без 500;
- модалка листается по страницам.

Перед изменениями прочитай:

- `SPEC_REVIEWS.md`;
- `src/main/resources/templates/fragments/reviews/review-form.html`;
- `src/main/resources/templates/fragments/modals/image-picker.html`;
- `src/main/java/ru/tattoo/maxsim/controller/client/ReviewsController.java`;
- `src/main/resources/static/js/modules/image.js`;
- `src/main/resources/static/js/modules/gallery.js`;
- `src/main/resources/static/js/modules/forms.js`.

## Обязательный контракт

1. Форма — один общий фрагмент, не дублировать разметку.
2. На странице ровно одна модалка `#infoModal`.
3. В форме:
   - `action="/reviews/import"`;
   - `data-fragment-name="fragment-reviews"`;
   - `data-container-selector=".fragment-reviews"`;
   - `th:object="${reviewsEntity}"`;
   - скрытое поле `_csrf`;
   - `#reviewImage`, `#reviewPlaceholder`, `#reviewImageName`.
4. CSRF:
   - meta `_csrf` в `<head>`;
   - hidden `_csrf` в форме.
5. Модалка:
   - `reviewPicker` имеет `th:if="${gallery != null}"`;
   - элементы выбора — `button[data-review-image]`;
   - пагинация — `data-review-page` / `data-review-size`.
6. JS:
   - `showModals()` открывает модалку;
   - клик по `[data-review-image]` вызывает `selectReviewImage(imageName)`;
   - после выбора обновляются превью и `#reviewImageName`, модалка закрывается;
   - пагинация заменяет `.review-picker` ответом `image-picker :: reviewPicker`.
7. Контроллер:
   - проверяет авторизацию;
   - берёт `userName` из `Principal`;
   - `object.setId(null)`;
   - сохраняет через `reviewService.create`;
   - `updateSection` добавляет `reviewsEntity`, `reviews`, `gallery`;
   - возвращает `reviews::fragment-reviews`.
8. `/contact` должен получать `reviewsEntity` и `gallery` из `ContactController`.
9. CSS:
   - форма — `pages/review-form.css`;
   - модалка — `components/modal.css`;
   - не добавлять inline-стили.
10. После изменения ассетов обновить cache-busting версии.

## Запрещено

- дублировать форму;
- убирать `_csrf`;
- возвращать целую страницу вместо фрагмента;
- использовать `.modal-img`;
- оставлять `gallery.items` без проверки на null;
- позволять `id` из формы перезаписывать чужой отзыв;
- менять несвязанные контроллеры и стили.

## Проверка

```bash
./mvnw -Dtest=ReviewPickerTemplateTest,ContactControllerTest,MapTemplateTest,FormMarkupTest test
```

Вручную:

1. `/reviews`: открыть модалку, выбрать изображение, проверить превью и `imageName`.
2. Отправить отзыв под авторизованным пользователем.
3. Проверить запись в БД и отсутствие 500.
4. Повторить на `/contact`.
5. Проверить пагинацию модалки.

В ответе укажи:

- какие файлы изменены;
- как проверено сохранение;
- какие тесты прошли;
- остались ли ограничения.
