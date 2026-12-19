# SEO и индексация

## Где редактировать

Админка → **Настройки**:

- вкладка **Head** — SEO title/description страниц:
  - Главная;
  - Галерея;
  - Эскизы;
  - Блог;
  - Отзывы;
  - О мастере / About;
  - Контакты.
- вкладка **Sitemap / robots**:
  - включение `sitemap.xml`;
  - список путей;
  - содержимое `robots.txt`.

## Как хранится

Все настройки лежат в `setting_website`:

```text
section=home-title       title=... description=...
section=gallery-title    title=... description=...
...
section=sitemap          title=true/false description=/paths
section=robots           description=User-agent: ...
```

## Что отдаётся

- `/sitemap.xml` — XML, собранный из секции `sitemap`;
- `/robots.txt` — текст из секции `robots`;
- HTML-страницы — title/description/canonical/OG/Twitter/JSON-LD из `SeoMeta`.

## Приватные страницы

`/lk`, `/admin`, `/login`, `/registration`, `/error`, `/api/**` получают:

```html
<meta name="robots" content="noindex,nofollow">
```

canonical и JSON-LD для них не выводятся.

## Проверка

```bash
curl -s https://r1-tattoo.ru/sitemap.xml
curl -s https://r1-tattoo.ru/robots.txt
```

## Подводные камни

- После изменения SEO-текстов кэш `siteChrome` должен быть очищен.
- Формы SEO должны отправлять скрытые `id` и `section`.
- Не создавайте дубликаты секций в `setting_website`.
- XML-значения экранируются.


## Что отмечать в полях

Списки страниц формируются автоматически из Spring MVC-маршрутов: если разработчик
добавит новый публичный `GET`-контроллер, страница появится в админке сама.

### Sitemap

- **Включить sitemap.xml** — галочка включает/выключает `/sitemap.xml`;
- **страницы** — отметьте чекбоксы тех публичных страниц, которые должны попасть
  в sitemap. Напротив каждой стоит рекомендация «Рекомендуется»;
- пути хранятся в `setting_website` (`section=sitemap`).

### robots.txt

- отметьте чекбоксами пути, которые нужно **закрыть** от роботов;
- у публичных страниц рекомендация «Рекомендуется оставить открытым»;
- у служебных разделов (`/admin`, `/lk`, `/login`, `/registration`, `/api/` и др.)
  рекомендация «Рекомендуется закрыть»;
- строки `User-agent: *`, `Allow: /` и `Sitemap:` добавляются в `robots.txt`
  автоматически.

## Как добавить сайт в Яндекс и Google

Инструкция открывается кнопкой **«Как добавить в Яндекс и Google»** на вкладке **Sitemap / robots** в модальном окне.

### Яндекс.Вебмастер

1. Откройте <https://webmaster.yandex.ru/sites/> и добавьте сайт.
2. Перейдите в **Индексирование → Файлы Sitemap**.
3. Добавьте `https://r1-tattoo.ru/sitemap.xml`.
4. Сохраните и нажмите **Проверить**.
5. `robots.txt` Яндекс читает автоматически с `/robots.txt`; проверьте его в
   **Инструменты → Анализ robots.txt**.

### Google Search Console

1. Откройте <https://search.google.com/search-console> и добавьте ресурс.
2. Перейдите в **Индексирование → Файлы Sitemap**.
3. Введите `https://r1-tattoo.ru/sitemap.xml`.
4. Нажмите **Отправить** и проверьте статус «Успешно».
5. `robots.txt` Google читает автоматически; проверьте его в
   **Настройки → robots.txt**.

Адреса sitemap/robots должны открываться без авторизации. Не удаляйте строку
`Sitemap:` из `robots.txt`.
