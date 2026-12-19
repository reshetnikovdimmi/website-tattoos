---
name: admin-crud-controllers
description: Use when adding or changing an admin controller for a JPA entity, or auditing admin controllers — CRUD controllers must extend CRUDController<E, Long> and use its standard import/image-import/delete endpoints.
---

# Admin CRUD controllers (правила проекта)

## Overview

Админские контроллеры для сущностей, у которых есть `CRUDService<E, K>`, наследуются от
`ru.tattoo.maxsim.controller.CRUDController<E, K>`. Это даёт единые endpoints:

```text
POST /{admin-url}/import          — сохранить текстовые поля (@ModelAttribute)
POST /{admin-url}/image-import    — сохранить изображение (+ поля)
POST /{admin-url}/delete-section/{id} — удалить сущность
```

## Hard rules

1. **Наследование обязательно**, если контроллер работает с сущностью через `CRUDService`.
2. Контроллер реализует только:
   - `getFragmentName()` — имя Thymeleaf-фрагмента;
   - `getService()` — `CRUDService<E, Long>`;
   - `updateSection(Model)` — данные для фрагмента;
   - `@GetMapping({"", "/"})` — возвращает `getFragmentName() + "::fragment"`.
3. **Не дублировать** `/import`, `/image-import`, `/delete-section/{id}` собственными
   `/save`/`/delete` методами.
4. **Особый случай `/image-import` для AboutPage**: `AboutMeAdminController` переопределяет
   `uploadImage(...)` с `@RequestParam(value="file", required=false)`, потому что форма
   «Основное» объединяет текст и необязательную картинку. Это зафиксировано в
   `SPEC_ADMIN_CRUD.md` и `docs/admin-crud.md`. Не копировать это поведение в другие
   контроллеры по умолчанию: для обычных сущностей использовать раздельные
   `/import` и `/image-import` или отдельный `POST /save`.
5. Формы в шаблоне отправляют на стандартные endpoints:
   - `action="/admin/<section>/import"`;
   - `action="/admin/<section>/image-import"` с `enctype="multipart/form-data"`.
6. Шаблон возвращает тот же `th:fragment`, имя которого передано в `data-fragment-name`.
7. **Не расширять исключение AboutPage** на остальные контроллеры без такой же
   объединённой singleton-формы и явной записи в документации.
8. **Исключения** (не CRUD-сущности, наследование не требуется):
   - `AdminController` — оболочка/агрегатор страниц;
   - `BackupSettingsController` — singleton-настройки + фоновые задачи;
   - `MailSettingsAdminController` — SMTP-настройки с валидацией;
   - `SiteVerificationAdminController` — сервис верификации не реализует `CRUDService`.

## Аудит

```bash
grep -R -n "class .*Controller" src/main/java/ru/tattoo/maxsim/controller/admin
```

Все контроллеры сущностей из списка выше должны содержать `extends CRUDController<..., Long>`.

## Проверка

```bash
./mvnw test
```

Плюс проверить страницу админки: загрузка фрагмента, сохранение текста, загрузка изображения.
