# SPEC — конвенции контроллеров (page vs fragment)

## 1. Правило

Один метод контроллера не должен угадывать, что вернуть. Ответ определяется **типом endpoint**:

| Endpoint | Ответ | Пример |
|---|---|---|
| Страница | всегда полный шаблон | `GET /gallery` → `gallery` |
| AJAX-фрагмент | всегда фрагмент | `GET /gallery?fragment=grid` → `gallery::galleryFilter` |
| CRUD/AJAX mutation | всегда фрагмент | `POST /admin/gallery/import` |
| REST/JSON | `@ResponseBody`/`ResponseEntity` | `/api/*`, `/sitemap.xml` |

Запрещено:

```java
@GetMapping
public String page(..., String fragment) {
    if ("grid".equals(fragment)) return "gallery::galleryFilter";
    return "gallery"; // смешение
}
```

Разрешено:

```java
@GetMapping({"", "/"})
public String page(...) {
    ...
    return "gallery";
}

@GetMapping(value = {"", "/"}, params = "fragment=grid")
public String fragment(...) {
    ...
    return "gallery::galleryFilter";
}
```

Spring выбирает более специфичный mapping с `params`.

## 2. Обязательные правила

1. Page endpoint не принимает `fragment` и не возвращает `::`.
2. Fragment endpoint возвращает только `template::fragment`, модалку или HTML-фрагмент.
3. Mutation endpoint (`POST/PUT/DELETE`) для AJAX возвращает фрагмент; для обычной формы — redirect/страницу отдельным методом.
4. Handler-методы `public`; `private @GetMapping` запрещён.
5. Контроллер не содержит бизнес-логики: query → service → model → view.
6. Имена:
   - `...Page`/`...` — страница;
   - `...Fragment`/`...Grid`/`...Modal` — фрагмент.
7. JS не должен получать полную страницу в AJAX:
   - `fragment=grid` для пагинации/фильтра;
   - `X-Requested-With: XMLHttpRequest` для форм.

## 3. Аудит проекта

Исправлено:

| Файл | Было | Стало |
|---|---|---|
| `GalleryController` | `gallery()` возвращал page или fragment | `gallery()` — page; `galleryFragment()` — fragment |
| `SketchesController` | `sketches()` возвращал page или fragment | `sketches()` — page; `sketchesFragment()` — fragment |
| `BlogAdminController` | `private @GetMapping` | `public` |
| `ReviewsAdminController` | `private @GetMapping` | `public` |
| `SettingWebsiteController` | `private @GetMapping` | `public` |
| `GalleryAdminController` | grid/wrapper выбирались по `fragment` | отдельные `gallery`/`galleryGridFragment` |
| `SketchersAdminController` | grid/wrapper выбирались по `fragment` | отдельные `sketches`/`sketchesGridFragment` |
| `BackupSettingsController` | неиспользуемый `fragment` param | убран |

Проверено и соответствует:

- `AdminController` — page `/admin`, fragment `/admin/home`;
- `GalleryAdminController`/`SketchersAdminController` — page/fragment разделены;
- `CRUDController` — только фрагменты;
- `GalleryController` legacy `/{style}/{page}/{number}` — фрагмент;
- `GalleryController` `/filter/style/{style}` — обычная страница (ссылка с главной);
- `MailSettingsAdminController` `/admin/mail` — страница;
- `SiteVerificationAdminController` `/admin/verification` — страница;
- `LkController`, `ReviewsController`, `BlogController`, `ContactController` — page и fragment разделены.

## 4. JS-контракт

- `pagination.js`: public → `/gallery?...&fragment=grid`; admin → `/admin/gallery?...&fragment=grid`.
- `forms.js`: POST + `X-Requested-With: XMLHttpRequest`; ответ — фрагмент.
- `gallery.js`: delete → `/admin/{kind}/delete-section/{id}?fragment=...`.
- `admin.js`: tabs → `/admin/{section}` → фрагмент.
- Никакой AJAX не вставляет полную страницу в контейнер.

### Боковые вкладки админки

Боковые вкладки (`Пользователи`, `Контакты`, `Logo`, вкладки главной, блога и отзывов) —
это `<a>` с `data-toggle="pill"`, а не `<button>`. Фрагменты админки загружаются через
`updateAdminFragment`, поэтому обработчик должен быть **делегированным** и не привязываться
к конкретному id. Селектор `#tabOption button` — запрещён.

Единый контракт в `main.js`:

```js
$(document)
    .off('click.adminTabs', '.nav-pills [data-toggle="pill"]')
    .on('click.adminTabs', '.nav-pills [data-toggle="pill"]', function (e) {
        e.preventDefault();
        $(this).tab('show');
    });
```

Покрываемые контейнеры:

| Раздел | id навигации |
|---|---|
| Настройки | `#tabOption` |
| Главная | `#v-home-tab` |
| Блог | `#v-pills-tab` |
| Отзывы | `#tabReviews` |

Верхнее меню админки (`nav-pills-dark`, `data-toggle="tab"`, `updateAdminFragment`) этим
обработчиком не затрагивается.

### Контейнер AJAX-раздела админки

Верхний контейнер в `admin.html` имеет уникальный id:

```html
<div class="tab-content" id="adminTabContent">
```

`admin.js` обязан обновлять только его:

```js
$(ADMIN_TAB_CONTENT).html(data); // '#adminTabContent'
```

Селектор `$(".tab-content").html(data)` запрещён: внутри фрагментов (главная, настройки,
отзывы) есть собственные `.tab-content`, поэтому широкий селектор заменяет и вложенные
контейнеры, создаёт дубли `id` и ломает боковые вкладки. После AJAX-загрузки в DOM должен
оставаться ровно один экземпляр каждого id (`#tabOption`, `#v-pills-contact` и т.д.).

## 5. Проверки

```bash
# page-методы не принимают fragment
grep -R -n "String fragment" src/main/java/ru/tattoo/maxsim/controller

# private mappings
grep -R -n -B3 "private .*(" src/main/java/ru/tattoo/maxsim/controller | grep Mapping

./mvnw -DskipTests test-compile
./mvnw -Dtest=GalleryPageControllerTest test
```

Ручное:
- `/gallery` — полная страница;
- фильтр/пагинация — обновляется только `.galleryFilter`;
- `/sketches` — полная страница, пагинация — фрагмент;
- admin tabs и CRUD — фрагменты;
- ошибка AJAX — модалка, не полная страница.
