package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.tattoo.maxsim.model.ContactInfo;

import java.util.Optional;

public interface ContactInfoRepository extends JpaRepository <ContactInfo, Long> {
    Optional<ContactInfo> findTopByOrderByIdDesc();
}
