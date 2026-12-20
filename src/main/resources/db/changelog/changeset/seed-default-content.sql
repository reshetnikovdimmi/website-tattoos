-- Абстрактные стартовые тексты для страниц сайта.
-- Обновляются только явные placeholder-значения из ранних миграций,
-- поэтому реальные данные, заполненные через админку, не затрагиваются.

UPDATE setting_website
SET title = 'Хлебные крошки', description = 'Фоновое изображение хлебных крошек'
WHERE section = 'breadcrumb' AND title = 'title' AND description = 'description';

UPDATE setting_website
SET title = 'Логотип', description = 'Логотип сайта'
WHERE section = 'logo' AND title = 'title' AND description = 'description';

UPDATE setting_website
SET title = 'Тату-студия — индивидуальные эскизы и татуировки',
    description = 'Тату-студия: индивидуальный подход, авторские эскизы и профессиональное выполнение татуировок.'
WHERE section = 'home-title' AND title = 'title' AND description = 'description';

UPDATE setting_website
SET title = 'Галерея работ — тату-студия',
    description = 'Примеры работ студии: стили, эскизы и реализованные проекты.'
WHERE section = 'gallery-title' AND title = 'title' AND description = 'description';

UPDATE setting_website
SET title = 'Эскизы татуировок — тату-студия',
    description = 'Авторские эскизы татуировок: выберите идею или обсудите индивидуальный проект.'
WHERE section = 'sketchers-title' AND title = 'title' AND description = 'description';

UPDATE setting_website
SET title = 'Блог тату-студии',
    description = 'Статьи и заметки о татуировках, стилях, уходе и подготовке к сеансу.'
WHERE section = 'blog-title' AND title = 'title' AND description = 'description';

UPDATE setting_website
SET title = 'Отзывы клиентов — тату-студия',
    description = 'Отзывы клиентов о работе студии и мастеров.'
WHERE section = 'reviews-title' AND title = 'title' AND description = 'description';

-- Значения по умолчанию для управления индексацией (если строк ещё нет).
INSERT INTO setting_website (section, title, description)
SELECT 'sitemap', 'true', '/\n/gallery\n/sketches\n/about-me\n/blog\n/reviews\n/contact'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM setting_website WHERE section = 'sitemap');

INSERT INTO setting_website (section, title, description)
SELECT 'robots', 'robots', '/admin\n/lk\n/login\n/registration\n/user-info\n/user-tattoos\n/profile-editing\n/api/'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM setting_website WHERE section = 'robots');

-- Абстрактные стартовые тексты для прайса.
UPDATE price_section
SET price = 'Тарифы', description = 'Выберите подходящий формат работы'
WHERE category_title = 'category_title';

UPDATE price_section
SET plan_name = 'Небольшая татуировка', price = 'от 5 000 ₽',
    description = 'Индивидуальный эскиз и аккуратная работа мастера',
    feature_1 = 'Индивидуальный эскиз', feature_2 = 'Консультация мастера'
WHERE plan_name = 'plan_name' AND id > 0 ORDER BY id LIMIT 1;

UPDATE price_section
SET plan_name = 'Средняя работа', price = 'от 10 000 ₽',
    description = 'Детализированная работа с проработкой теней',
    feature_1 = 'Индивидуальный эскиз', feature_2 = 'Проработка деталей'
WHERE plan_name = 'plan_name' AND id > 0 ORDER BY id LIMIT 1;

UPDATE price_section
SET plan_name = 'Большой проект', price = 'от 20 000 ₽',
    description = 'Масштабная работа: рукав, спина или авторский проект',
    feature_1 = 'Индивидуальный проект', feature_2 = 'Несколько сеансов'
WHERE plan_name = 'plan_name' AND id > 0 ORDER BY id LIMIT 1;

-- Абстрактные стартовые тексты для блога.
UPDATE blog
SET title = 'Заголовок статьи', subtitle = 'Краткое вступление о татуировках', content = 'Текст статьи'
WHERE section = 'blog-text' AND title = 'title placeholder';

UPDATE blog
SET title = 'Заголовок блога', subtitle = 'Краткое описание блога', content = 'Текст блога'
WHERE section = 'blog-title' AND title = 'title placeholder';

UPDATE blog
SET title = 'Цитата о татуировках', subtitle = 'Автор цитаты', content = ''
WHERE section = 'blog-quote' AND title = 'title placeholder';

UPDATE blog
SET title = 'Дополнительный раздел', subtitle = 'Текст дополнительного раздела', content = ''
WHERE section = 'blog-more-title' AND title = 'title placeholder';

-- Контакты: убираем технический placeholder, если его ещё не заменили.
UPDATE contact_info
SET name = 'Тату-студия'
WHERE name = 'name';

UPDATE contact_info
SET map_iframe = ''
WHERE map_iframe = 'HTML-код iframe для вставки карты';
