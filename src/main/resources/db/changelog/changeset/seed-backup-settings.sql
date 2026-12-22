-- Стартовая строка настроек бэкапа (если её ещё нет).
INSERT INTO backup_settings (provider, backup_dir, enabled, updated_at)
SELECT 'YANDEX_DISK', '/tattoo-backups', 1, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM backup_settings WHERE provider = 'YANDEX_DISK');
