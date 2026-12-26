package ru.tattoo.maxsim.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.tattoo.maxsim.model.WorkSchedule;

import java.util.List;
import java.util.Optional;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, Long> {
    Optional<WorkSchedule> findByDayOfWeek(Integer dayOfWeek);

    List<WorkSchedule> findAllByOrderByDayOfWeekAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkSchedule w where w.dayOfWeek = :dayOfWeek")
    Optional<WorkSchedule> findForUpdate(@Param("dayOfWeek") int dayOfWeek);
}
