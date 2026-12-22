# Дефолтное состояние приложения

Документ фиксирует единый стандарт: как в проекте устроены начальные данные, пустые состояния и
чтение singleton-настроек.

## Стандарт

### Начальные данные

- начальный контент лежит в Liquibase-миграциях:
  `src/main/resources/db/changelog/changeset/`;
- большие тексты — в отдельных `.sql` файлах, подключаемых через `sqlFile`;
- миграции идемпотентны: `WHERE NOT EXISTS` или `preConditions`;
- существующие пользовательские данные не перезаписываются;
- тексты абстрактные, но объясняют назначение поля.

### Чтение

- GET-запросы **не создают** записи;
- сервисы используют `findFirst...`, `Optional`, безопасный объект в памяти;
- `getOrCreate()` / `getDefaultOrCreate()` / `createDefault()` в местах чтения запрещены;
- запись выполняется только при сохранении формы/настройки.

### UI

- нет данных → публичная страница показывает пустое состояние;
- админка → пустая форма с подсказкой и `placeholder`;
- для картинок есть fallback;
- для списков — общая заглушка в `fragments/media/grid.html`.

## Где что реализовано

| Сущность | Seed | Чтение | Пустое состояние |
|---|---|---|---|
| AboutPage | `seed-about-page.sql` | `AboutPageService.getPage()` | блок «Информация о студии скоро появится»; подсказка в админке |
| Hero | `seed-home-hero.sql` | `HomeService.findAll()` | fallback в `hero.html` |
| SEO / sitemap / robots | `seed-default-content.sql` | `SeoSettingsService.getSettings()` | пустой sitemap/robots |
| MailSettings | `create-mail-settings-table.yaml` | `findFirstByOrderByIdAsc()` | дефолтный объект без записи |
| BackupSettings | `seed-backup-settings.sql` | `BackupSettingsService.getSettings()` | in-memory дефолт без записи |
| Blog / Price / Contact | `seed-default-content.sql` | обычное чтение | пустые состояния/заглушки |
| Gallery / Sketches | нет, пользовательский контент | `PageResult` | `media-grid__empty` |
| Reviews | нет, пользовательский контент | `ReviewService` | `empty-reviews` |

## Проверка

```bash
./mvnw test
```

Команды аудита:

```bash
grep -R -n "getOrCreate\|getDefaultOrCreate\|createDefault\|DEFAULT_" src/main/java/ru/tattoo/maxsim
grep -R -n "th:if.*empty\|th:unless\|empty-state\|скоро появ" src/main/resources/templates
```

## Что осталось техническим долгом

- inline `onclick` в административных и legacy-шаблонах — обработчики вызывают глобальные JS-функции;
- динамические inline `style` для показа/скрытия элементов и стандартный noscript-пиксель Метрики;
- `MailSettingsServiceImpl.resetToDefault()` — явное действие пользователя, дефолты заданы в Java;
- коллекции главной страницы без изображений (`feature`, `about`, `classes`, `chooseus`, `video`, `review`)
  используют шаблонные пустые состояния, а не seed-записи.
