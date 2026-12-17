package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.tattoo.maxsim.model.SeoSettings;

public interface SeoSettingsRepository extends JpaRepository<SeoSettings, Long> {
}
