-- Абстрактный стартовый слайд hero.
-- Добавляется только если в home_hero_section ещё нет записей.
INSERT INTO home_hero_section (
    home_id,
    image_name,
    title,
    subtitle,
    description,
    section,
    display_order,
    is_active
)
SELECT
    h.id,
    NULL,
    'Тату-студия, где ценят индивидуальный подход',
    'Индивидуальные эскизы и профессиональное выполнение татуировок',
    'Расскажите о студии, мастере и принципах работы.',
    'home',
    0,
    1
FROM home h
WHERE NOT EXISTS (SELECT 1 FROM home_hero_section)
ORDER BY h.id
LIMIT 1;
