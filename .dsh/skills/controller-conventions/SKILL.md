# Controller conventions (page vs fragment)

## Rule

- **Page endpoint** always returns a full view name (`gallery`, `admin`, `lk`) and never takes
  a `fragment` parameter.
- **Fragment endpoint** always returns a fragment/modal (`gallery::galleryFilter`,
  `fragment-admin/gallery::galleryGridContainer`) and never a full page.
- **AJAX mutation** always returns a fragment.
- Do not implement `if (fragment) return fragment; else return page;` in one method.

## Preferred split

```java
@GetMapping({"", "/"})
public String page(...) { return "gallery"; }

@GetMapping(value = {"", "/"}, params = "fragment=grid")
public String fragment(...) { return "gallery::galleryFilter"; }
```

Legacy path endpoints may remain fragment-only.

## Visibility

Every `@GetMapping`/`@PostMapping` handler is `public`. Private mapped handlers are forbidden.
Helper methods may be private.

## Thin controller

`@RequestParam` → query/DTO → service → model → view. No repository, file or pagination logic.

## JS contract

- AJAX pagination/filter sends `fragment=grid`.
- Forms send `X-Requested-With: XMLHttpRequest`.
- Frontend inserts only the expected fragment into `data-target`.
- Never insert a full page into a modal/container.

## Admin sidebar tabs

Admin sidebar tabs are anchors, not buttons:

```html
<a class="nav-link" data-toggle="pill" href="#v-pills-users">Пользователи</a>
```

Fragments are loaded by `updateAdminFragment`, so bind a delegated handler, never
`#tabOption button` and never a direct handler that disappears with the fragment.

```js
$(document)
    .off('click.adminTabs', '.nav-pills [data-toggle="pill"]')
    .on('click.adminTabs', '.nav-pills [data-toggle="pill"]', function (e) {
        e.preventDefault();
        $(this).tab('show');
    });
```

Covers settings (`#tabOption`), home (`#v-home-tab`), blog (`#v-pills-tab`) and
reviews (`#tabReviews`). The top admin nav (`nav-pills-dark`, `data-toggle="tab"`) is
not affected.

`admin.html` owns the unique AJAX container `#adminTabContent`. `admin.js` must update
only that element:

```js
$('#adminTabContent').html(data);
```

Never use `$('.tab-content').html(data)`: admin fragments contain nested `.tab-content`
blocks, so the broad selector clones whole fragments, duplicates ids such as
`#tabOption` / `#v-pills-contact`, and makes sidebar clicks target hidden duplicates.

## Verification

```bash
grep -R -n "String fragment" src/main/java/ru/tattoo/maxsim/controller
grep -R -n -B3 "private .*(" src/main/java/ru/tattoo/maxsim/controller | grep Mapping
./mvnw -Dtest=GalleryPageControllerTest test
```
