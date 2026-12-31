package com.threadwork.repository;
import com.threadwork.model.WaitlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {
  Optional<WaitlistEntry> findByContact(String contact);
  /** Place in line: how many signed up up to and including this one. */
  long countByIdLessThanEqual(Long id);
  List<WaitlistEntry> findAllByOrderByIdAsc();
}
