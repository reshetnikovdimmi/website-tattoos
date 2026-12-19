# SPEC — админские CRUD-контроллеры

## 1. Цель

Единый контракт для админских контроллеров, работающих с JPA-сущностями через
`CRUDService<E, Long>`.

## 2. Базовый класс

```java
public class AboutMeAdminController extends CRUDController<AboutPage, Long>
```

Контроллер реализует:

| Метод | Назначение |
|---|---|
| `getFragmentName()` | имя Thymeleaf-фрагмента, например `fragment-admin/about-me` |
| `getService()` | сервис сущности (`AboutPageService`) |
| `updateSection(Model)` | модель для фрагмента (`aboutPage`) |
| `@GetMapping({"", "/"})` | вернуть `fragment-admin/about-me::about-me` |

## 3. Наследуемые endpoints

`CRUDController` даёт:

```text
POST /admin/<section>/import
POST /admin/<section>/image-import
POST /admin/<section>/delete-section/{id}
```

Формы используют эти URL; собственные `/save` и `/delete` не добавляются.

### Документированный особый случай: `/image-import` в AboutPage

> **Важно:** поведение `/admin/about-me/image-import` — специальное исключение для
> singleton-страницы «Обо мне», а не общий шаблон для остальных CRUD-контроллеров.

Обычный контракт `CRUDController.uploadImage` требует файл и сохраняет изображение.
`AboutMeAdminController` переопределяет метод, потому что форма «Основное» объединяет
текст и необязательную картинку и отправляет всё одним запросом. Поэтому для
`AboutPage`:

- endpoint `/admin/about-me/image-import` принимает `file` как **необязательный**;
- с файлом вызывается `saveImg(fileImport, object)`;
- без файла вызывается `create(object)`, то есть сохраняется только текст.

Для новых контроллеров этот приём не рекомендуется по умолчанию: используйте
раздельные формы `/import` и `/image-import` либо отдельный `POST /save` в
самостоятельном контроллере. Повторять override можно только для такого же
singleton-редактора с объединённой формой и с явной записью в документации.

```java
@Override
@PostMapping("/image-import")
public String uploadImage(@ModelAttribute("entity") AboutPage object,
                          @RequestParam(value = "file", required = false) MultipartFile fileImport,
                          @RequestParam(value = "fragment", required = false) String fragmentName,
                          Model model) ...
```

- файл есть → `aboutPageService.saveImg(fileImport, object)`;
- файла нет → `aboutPageService.create(object)`.

Старый контракт не меняется: для остальных контроллеров `/image-import` по-прежнему
требует файл.

```java
@Override
@PostMapping("/image-import")
public String uploadImage(@ModelAttribute("entity") AboutPage object,
                          @RequestParam(value = "file", required = false) MultipartFile fileImport,
                          @RequestParam(value = "fragment", required = false) String fragmentName,
                          Model model) ...
```

- файл есть → `aboutPageService.saveImg(fileImport, object)`;
- файла нет → `aboutPageService.create(object)`.

## 4. Исключения

Наследование не требуется, если контроллер не является CRUD-сущностью:

| Контроллер | Причина |
|---|---|
| `AdminController` | оболочка админки и загрузка фрагментов |
| `BackupSettingsController` | singleton-настройки и фоновые задачи бэкапа |
| `MailSettingsAdminController` | SMTP-настройки с валидацией и тестами |
| `SiteVerificationAdminController` | `SiteVerificationService` не реализует `CRUDService` |

## 5. Аудит текущих контроллеров

Наследуют `CRUDController`:

- `AboutMeAdminController` — исправлен; для него документирован особый случай
  необязательного файла в `/admin/about-me/image-import`;
- `AboutSectionController`;
- `BlogAdminController`;
- `ChooseusSectionController`;
- `ClassesSectionController`;
- `FeatureSectionController`;
- `GalleryAdminController`;
- `HeroSectionController`;
- `PriceSectionController`;
- `ReviewsAdminController`;
- `ReviewSectionController`;
- `SettingWebsiteController`;
- `SketchersAdminController`;
- `VideoController`.

## 6. Проверка

```bash
./mvnw test
grep -R -n "class .*Controller" src/main/java/ru/tattoo/maxsim/controller/admin
```
