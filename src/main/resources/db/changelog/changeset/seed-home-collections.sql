-- Абстрактные стартовые записи для коллекций главной страницы.
-- Каждый блок добавляет записи только если соответствующая таблица пустая.

INSERT INTO feature_section (home_id, image_name, title, description, section, icon_class)
SELECT h.id, NULL, 'Авторский эскиз', 'Индивидуальная разработка под вашу идею.', 'feature', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM feature_section)
UNION ALL
SELECT h.id, NULL, 'Стерильность', 'Одноразовые расходники и сертифицированные пигменты.', 'feature', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM feature_section)
UNION ALL
SELECT h.id, NULL, 'Опыт', 'Индивидуальный подход к каждой работе.', 'feature', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM feature_section);

INSERT INTO about_section (home_id, image_name, title, subtitle, content, section)
SELECT h.id, NULL, 'О студии', 'Тату-студия', 'Расскажите здесь об опыте мастеров, специализации студии и подходе к каждой работе.', 'about'
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM about_section);

INSERT INTO classes_section (home_id, image_name, name, description, details, category_title, section)
SELECT h.id, NULL, 'От небольших надписей до масштабных проектов', 'РАБОТАЮ ПО ВСЕМ ЗОНАМ ТЕЛА', NULL, 'class-title', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM classes_section)
UNION ALL
SELECT h.id, NULL, 'РУКА', 'Предплечье, кисть, плечо. От небольших символов до полноценных рукавов.', NULL, 'container-fluid', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM classes_section)
UNION ALL
SELECT h.id, NULL, 'НОГА', 'Голень, бедро, стопа. Крупные сюжеты и детализированные работы.', NULL, 'container-fluid', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM classes_section)
UNION ALL
SELECT h.id, NULL, 'СПИНА', 'Полная спина или отдельные зоны. Многодневные проекты от эскиза до результата.', NULL, 'container-fluid', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM classes_section)
UNION ALL
SELECT h.id, NULL, 'ГРУДЬ', 'Грудь, ключицы, рёбра. Симметричные композиции и крупные детализированные работы.', NULL, 'container-fluid', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM classes_section);

INSERT INTO chooseus_section (home_id, image_name, title, description, icon_class, feature_1, feature_2, category_title, section)
SELECT h.id, NULL, 'Почему выбирают нас', 'Несколько причин доверить идею именно нам', NULL, NULL, NULL, 'Classes-title', NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM chooseus_section)
UNION ALL
SELECT h.id, NULL, 'Авторские эскизы', 'Не копируем чужие работы. Каждый эскиз рисуем с нуля под вас.', NULL, NULL, NULL, NULL, NULL
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM chooseus_section);

INSERT INTO videos (home_id, title, description, video_url, preview_image, display_order, is_active)
SELECT h.id, 'Добавьте видео', 'Замените этот блок на своё видео в админ-панели.', '', NULL, 0, 1
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM videos);

INSERT INTO review_section (button_text, description, display_order, home_id, image_name, is_active, link_url, section_type, title)
SELECT 'Оставить отзыв', 'Присоединяйся', 0, h.id, NULL, 1, '/reviews', NULL, 'Следуй за мной:'
FROM home h
WHERE h.section = 'home' AND NOT EXISTS (SELECT 1 FROM review_section);
