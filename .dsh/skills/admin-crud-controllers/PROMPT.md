# PROMPT_ADMIN_CRUD — промт для исполнителя

> Сначала прочитай `SPEC_ADMIN_CRUD.md` и `.dsh/skills/admin-crud-controllers/SKILL.md`.

Ты работаешь с Java/Spring Boot/Thymeleaf проектом `website-tattoos`.

## Задача

Привести админский контроллер сущности к `CRUDController<E, Long>` и проверить остальные
админские контроллеры.

## Правила

- Если сервис контроллера реализует `CRUDService<E, Long>` — контроллер обязан
  `extends CRUDController<E, Long>`.
- Реализуй `getFragmentName`, `getService`, `updateSection`; GET отдаёт фрагмент.
- Используй стандартные endpoints `/import`, `/image-import`, `/delete-section/{id}`.
- Не добавляй собственные `/save`/`/delete`, если хватает базовых.
- Для формы «текст + необязательная картинка» переопредели `uploadImage` с
  `@RequestParam(value="file", required=false)` только для singleton-страницы
  (`AboutMeAdminController` — документированный особый случай `/image-import`);
  для обычных сущностей используй раздельные `/import` и `/image-import`.
- Проверь, что фрагмент и `data-fragment-name` совпадают.
- Проведи аудит всех классов `controller.admin` и зафиксируй исключения.

## Порядок работы

1. `grep -R -n "class .*Controller" src/main/java/ru/tattoo/maxsim/controller/admin`
2. Найди контроллеры без `extends CRUDController` и проверь, есть ли у их сервиса `CRUDService`.
3. Исправь контроллер и шаблон(ы) формы.
4. Обнови/добавь тесты контроллера и шаблона.
5. Запусти `./mvnw test`.
6. Отчёт: какие контроллеры изменены, какие исключения и почему.

## Ожидаемый отчёт

1. Изменённые файлы.
2. Результат `./mvnw test`.
3. Список контроллеров с `extends CRUDController` и исключений.
4. Коммит.
