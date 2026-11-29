package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.BackupSettings;
import ru.tattoo.maxsim.model.DTO.DiskItem;
import ru.tattoo.maxsim.service.BackupJobService;
import ru.tattoo.maxsim.service.BackupRunRegistry;
import ru.tattoo.maxsim.service.BackupSettingsService;
import ru.tattoo.maxsim.service.RestoreJobService;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Логика эндпоинтов бэкапа. Доступ по роли ADMIN обеспечивается правилом
 * {@code /admin/**} в SecurityConfig, здесь проверяется контракт ответов.
 */
class BackupEndpointsTest {

    private final BackupSettingsService settingsService = mock(BackupSettingsService.class);
    private final BackupJobService jobService = mock(BackupJobService.class);
    private final RestoreJobService restoreJobService = mock(RestoreJobService.class);
    private final BackupSettingsController controller =
        new BackupSettingsController(settingsService, jobService, restoreJobService);

    @Test
    void fragmentShouldExposeBackupSetsAndUseCorrectView() {
        BackupSettings settings = new BackupSettings();
        settings.setBackupDir("/tattoo-backups");
        when(settingsService.getOrCreate()).thenReturn(settings);
        when(settingsService.listBackups()).thenReturn(List.of(
                item("db_2026-01-01_03-00-00.sql.gz", "file", 100),
                item("images_2026-01-01_03-00-00.tar.gz", "file", 200)));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.getFragment(model);

        assertThat(view).isEqualTo("fragment-admin/settings :: backup-settings");
        assertThat(model.get("backupSets")).asList().hasSize(1);
        assertThat(model.get("backupError")).isNull();
    }

    @Test
    void fragmentShouldReportBackupListErrorInsteadOfSilentlyEmpty() {
        BackupSettings settings = new BackupSettings();
        when(settingsService.getOrCreate()).thenReturn(settings);
        when(settingsService.listBackups()).thenThrow(new IllegalStateException("disk unavailable"));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.getFragment(model);

        assertThat(view).isEqualTo("fragment-admin/settings :: backup-settings");
        assertThat(model.get("backupSets")).asList().isEmpty();
        assertThat((String) model.get("backupError")).contains("Не удалось получить список бэкапов");
    }

    private DiskItem item(String name, String type, long size) {
        DiskItem item = new DiskItem();
        item.setName(name);
        item.setType(type);
        item.setSize(size);
        return item;
    }

    @Test
    void createShouldStartBackup() {
        when(jobService.start()).thenReturn(true);

        Map<String, Object> body = controller.create().getBody();

        assertThat(body).containsEntry("success", true).containsEntry("started", true);
    }

    @Test
    void createShouldRejectSecondRun() {
        when(jobService.start()).thenReturn(false);

        Map<String, Object> body = controller.create().getBody();

        assertThat(body).containsEntry("success", false);
        assertThat((String) body.get("error")).contains("уже выполняется");
    }

    @Test
    void restoreShouldRequireConfirmation() {
        Map<String, Object> body = controller.restore("2026-01-01_03-00-00", null).getBody();

        assertThat(body).containsEntry("success", false);
        assertThat((String) body.get("error")).contains("не подтверждено");
    }

    @Test
    void restoreShouldStartRestoreJob() {
        when(jobService.isRunning()).thenReturn(false);
        when(restoreJobService.start("2026-01-01_03-00-00")).thenReturn(true);

        Map<String, Object> body = controller.restore("2026-01-01_03-00-00", "RESTORE").getBody();

        assertThat(body).containsEntry("success", true).containsEntry("started", true);
    }

    @Test
    void restoreShouldRejectWhileBackupIsRunning() {
        when(jobService.isRunning()).thenReturn(true);

        Map<String, Object> body = controller.restore("2026-01-01_03-00-00", "RESTORE").getBody();

        assertThat(body).containsEntry("success", false);
        assertThat((String) body.get("error")).contains("Идёт создание бэкапа");
    }

    @Test
    void createShouldRejectWhileRestoreIsRunning() {
        when(restoreJobService.isRunning()).thenReturn(true);

        Map<String, Object> body = controller.create().getBody();

        assertThat(body).containsEntry("success", false);
        assertThat((String) body.get("error")).contains("восстановление");
    }

    @Test
    void statusShouldExposeRegistryState() {
        Instant started = Instant.parse("2026-01-01T03:00:00Z");
        Instant finished = Instant.parse("2026-01-01T03:00:10Z");
        when(jobService.status()).thenReturn(new BackupRunRegistry.Snapshot(
            BackupRunRegistry.State.SUCCESS, "Бэкап создан", "/tattoo-backups", started, finished));

        ResponseEntity<Map<String, Object>> response = controller.status();

        assertThat(response.getBody())
            .containsEntry("state", "SUCCESS")
            .containsEntry("running", false)
            .containsEntry("dir", "/tattoo-backups")
            .containsEntry("startedAt", started.toString())
            .containsEntry("finishedAt", finished.toString());
    }

    @Test
    void statusShouldReportRunningFlag() {
        when(jobService.status()).thenReturn(new BackupRunRegistry.Snapshot(
            BackupRunRegistry.State.RUNNING, "Бэкап выполняется", null, Instant.now(), null));

        assertThat(controller.status().getBody()).containsEntry("running", true);
    }
}
