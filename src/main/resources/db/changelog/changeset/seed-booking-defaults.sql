-- Стартовые услуги и рабочее расписание. Добавляются только в пустые таблицы.
INSERT INTO booking_service_item (title, description, duration_minutes, price_from, active, display_order)
SELECT 'Консультация и эскиз', 'Обсуждение идеи, разработка индивидуального эскиза.', 60, NULL, TRUE, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM booking_service_item);

INSERT INTO booking_service_item (title, description, duration_minutes, price_from, active, display_order)
SELECT 'Тату-сеанс', 'Нанесение татуировки по согласованному эскизу.', 180, NULL, TRUE, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM booking_service_item);

INSERT INTO work_schedule (day_of_week, start_time, end_time, active)
SELECT 1, '10:00:00', '20:00:00', TRUE FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_schedule)
UNION ALL SELECT 2, '10:00:00', '20:00:00', TRUE FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_schedule)
UNION ALL SELECT 3, '10:00:00', '20:00:00', TRUE FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_schedule)
UNION ALL SELECT 4, '10:00:00', '20:00:00', TRUE FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_schedule)
UNION ALL SELECT 5, '10:00:00', '20:00:00', TRUE FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_schedule)
UNION ALL SELECT 6, '10:00:00', '20:00:00', TRUE FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_schedule)
UNION ALL SELECT 7, '10:00:00', '18:00:00', FALSE FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM work_schedule);
