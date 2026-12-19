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

### Исключение: необязательное изображение

Если форма объединяет текст и необязательную картинку, контроллер переопределяет
`uploadImage`:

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

- `AboutMeAdminController` — исправлен;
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
