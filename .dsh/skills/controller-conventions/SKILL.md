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

## Verification

```bash
grep -R -n "String fragment" src/main/java/ru/tattoo/maxsim/controller
grep -R -n -B3 "private .*(" src/main/java/ru/tattoo/maxsim/controller | grep Mapping
./mvnw -Dtest=GalleryPageControllerTest test
```
