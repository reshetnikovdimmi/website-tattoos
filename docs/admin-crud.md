# Админские CRUD-контроллеры

## Правило

Если админский контроллер управляет сущностью через `CRUDService`, он должен
наследоваться от `CRUDController<E, Long>`.

## Минимальный контроллер

```java
@Controller
@RequestMapping("/admin/example")
public class ExampleAdminController extends CRUDController<Example, Long> {

    @Autowired
    private ExampleService exampleService;

    @Override
    protected String getFragmentName() {
        return "fragment-admin/example";
    }

    @Override
    protected CRUDService<Example, Long> getService() {
        return exampleService;
    }

    @Override
    protected void updateSection(Model model) {
        model.addAttribute("items", exampleService.findAll());
    }

    @GetMapping({"", "/"})
    public String page(Model model) {
        updateSection(model);
        return getFragmentName() + "::example";
    }
}
```

## Готовые URL

```text
POST /admin/example/import
POST /admin/example/image-import
POST /admin/example/delete-section/{id}
```

Формы должны отправлять запросы на эти адреса. По умолчанию `/image-import` требует
файл и сохраняет изображение.

### Особый случай: `/image-import` для AboutPage

`POST /admin/about-me/image-import` — **документированное исключение** из общего
контракта. Форма «Основное» на странице «Обо мне» объединяет текст и необязательное
изображение, поэтому `AboutMeAdminController` переопределяет `uploadImage` и делает
`file` необязательным:

- файл выбран → `saveImg(file, object)`;
- файл не выбран → `create(object)`, сохраняется только текст.

Не копируйте это поведение в другие CRUD-контроллеры без необходимости. Для обычных
сущностей используйте раздельные формы и стандартные `/import` и `/image-import`; если
нужен объединённый редактор, предпочтительнее отдельный `POST /save` в самостоятельном
контроллере. Повторение override допустимо только для такого же singleton-редактора и
должно быть отражено в документации.

## Исключения

Не наследуются контроллеры, которые не являются CRUD-сущностями:

- `AdminController` — оболочка админки;
- `BackupSettingsController` — настройки бэкапа и фоновые задания;
- `MailSettingsAdminController` — SMTP-настройки;
- `SiteVerificationAdminController` — сервис верификации не является `CRUDService`.

## Аудит

```bash
grep -R -n "class .*Controller" src/main/java/ru/tattoo/maxsim/controller/admin
```

## Пример: «Обо мне»

- `AboutMeAdminController extends CRUDController<AboutPage, Long>`;
- GET `/admin/about-me` → `fragment-admin/about-me::about-me`;
- форма → `POST /admin/about-me/image-import`;
- без файла сохраняется только текст, с файлом — изображение и текст;
- это **особый случай** для `/image-import`: в отличие от остальных контроллеров файл
  здесь необязателен, поведение зафиксировано в `SPEC_ADMIN_CRUD.md`.
