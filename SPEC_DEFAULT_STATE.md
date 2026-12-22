# SPEC — дефолтное состояние и начальные данные

## 1. Цель

Единый контракт для страниц, singleton-настроек и контентных записей:

1. Начальный контент хранится в **Liquibase-миграциях**, а не в Java-константах.
2. Чтение (GET) **никогда не пишет** в БД.
3. Если данных нет — UI показывает **явное пустое состояние**, а не падает и не подставляет скрытый текст из кода.
4. Админка показывает пустую форму с подсказками, сохранение создаёт запись.

## 2. Правила

### 2.1. Начальные данные

- Дефолтные тексты/строки добавляются отдельными Liquibase-миграциями.
- Миграция должна быть безопасной для существующей БД:
  - `WHERE NOT EXISTS` или `preConditions` (`sqlCheck` / `tableExists`);
  - не перезаписывать данные, изменённые пользователем;
  - placeholder-значения ранних миграций обновляются только по точному совпадению.
- Для больших текстов использовать `sqlFile` (UTF-8), а не длинные строки в Java/YAML.
- Тексты — абстрактные, но понятные: что за поле и что в нём писать.

### 2.2. Сервисы и репозитории

- Запрещены `getOrCreate()`, `getDefaultOrCreate()`, `createDefault()` в методах чтения.
- Чтение:
  - `Optional<Entity> getPage()` / `Entity getSettings()` / `findFirst...().orElseGet(...)`;
  - при отсутствии строки возвращается `Optional.empty()` или безопасный in-memory объект **без сохранения**.
- Создание/обновление записи — только в POST-обработчиках (`save`, `create`, `update`, `saveImg`) или явных reset-операциях.
- Тесты должны проверять, что чтение не вызывает `repository.save(...)`.

### 2.3. UI

- Публичная страница при отсутствии/пустых данных показывает пустое состояние.
- Админка при отсутствии записи показывает пустую форму, подсказку и `placeholder` в полях.
- Изображения имеют fallback (`/img/about-us.jpg`, `/img/avatar.jpg` и т.п.).
- Для списков используется общая заглушка (например `fragments/media/grid.html`).

## 3. Текущее состояние приложения

| Область | Начальные данные | Чтение | Пустое состояние |
|---|---|---|---|
| `AboutPage` | `seed-about-page` | `getPage()` → `Optional` | `/about-me`: «Информация о студии скоро появится»; админка: подсказка «Страница ещё не заполнена» |
| Hero | `seed-home-hero` | `homeService.findAll()` | `hero.html` fallback |
| SEO/sitemap/robots | `seed-default-content` | `SeoSettingsService.getSettings()` | пустой sitemap/robots без записи |
| MailSettings | `create-mail-settings-table` | `findFirstByOrderByIdAsc()` | объект с дефолтными полями без записи |
| BackupSettings | `seed-backup-settings` | `getSettings()` | in-memory дефолт без записи |
| Блог, прайс, контакты | `seed-default-content` | обычное чтение | заглушки/пустые состояния |
| Галерея, эскизы | нет (пользовательский контент) | `PageResult` | `media-grid__empty` |
| Отзывы | нет (пользовательский контент) | `reviewService` | `empty-reviews` |

## 4. Аудит перед изменениями

```bash
grep -R -n "getOrCreate\|getDefaultOrCreate\|createDefault\|DEFAULT_" src/main/java/ru/tattoo/maxsim
grep -R -n "th:if.*empty\|th:unless\|empty-state\|скоро появ" src/main/resources/templates
grep -R -n "sqlFile\|insert:" src/main/resources/db/changelog/changeset
```

Новые страницы/сущности не должны возвращать `getOrCreate()` и Java-константы с контентом.

## 5. Проверка

```bash
./mvnw test
```

Плюс ручная проверка на чистой БД: миграции создают ожидаемые строки, публичные страницы показывают
контент или пустое состояние, админка открывает пустую форму.
