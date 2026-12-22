---
name: default-state-standards
description: Use when adding or auditing initial data, default content, seeds, empty states or read-only singleton services — defaults must live in Liquibase, services must not create rows on GET, and UI must show empty states.
---

# Default state standards (правила проекта)

## Hard rules

1. Начальный контент — только Liquibase-миграции (`sqlFile` + YAML), не Java-константы.
2. Миграции безопасны для существующей БД: `WHERE NOT EXISTS` / `preConditions`, не перезаписывают пользовательские данные.
3. Сервисы не имеют `getOrCreate()` / `getDefaultOrCreate()` / `createDefault()` в GET-путях.
4. Чтение возвращает `Optional` или безопасный объект в памяти, без `save`.
5. Запись в БД — только в POST/save/update/reset.
6. UI: публичная страница показывает пустое состояние; админка — пустую форму, подсказку и `placeholder`.
7. Для отсутствующей картинки — fallback.
8. Тест на чтение проверяет отсутствие `repository.save(...)`.

## Типовые ошибки

- `orElseGet(() -> repository.save(new Entity()))` в `getSettings()`.
- Дефолтный текст в `private static final String DEFAULT_...` сервиса.
- `INSERT INTO ...` без проверки существующих данных — перезаписывает контент.
- `th:each` по `carousel[0]` без проверки `carousel` — SpEL-ошибка на пустой БД.
- Пустая страница без сообщения вместо empty state.

## Проверка

```bash
grep -R -n "getOrCreate\|getDefaultOrCreate\|createDefault" src/main/java
grep -R -n "DEFAULT_" src/main/java/ru/tattoo/maxsim/service
grep -R -n "th:unless\|empty\|скоро появ" src/main/resources/templates
./mvnw test
```
