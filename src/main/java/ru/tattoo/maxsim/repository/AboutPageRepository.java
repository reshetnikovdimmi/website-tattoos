package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.tattoo.maxsim.model.AboutPage;

import java.util.Optional;

public interface AboutPageRepository extends JpaRepository<AboutPage, Long> {
    Optional<AboutPage> findFirstByOrderByIdAsc();
}
