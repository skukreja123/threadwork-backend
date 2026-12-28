package com.threadwork.repository;
import com.threadwork.model.AiUsageDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
public interface AiUsageRepository extends JpaRepository<AiUsageDay, LocalDate> {
  /** Adds one picture to the day's count, in one statement, so two pictures drawn at once are both counted. */
  @Modifying @Transactional
  @Query(value = "INSERT INTO ai_usage (day, pictures) VALUES (:day, 1) "
      + "ON CONFLICT (day) DO UPDATE SET pictures = ai_usage.pictures + 1", nativeQuery = true)
  int addOne(@Param("day") LocalDate day);
  List<AiUsageDay> findByDayGreaterThanEqualOrderByDayAsc(LocalDate from);
}
