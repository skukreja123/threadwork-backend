package com.threadwork.repository;
import com.threadwork.model.SavedDesign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
public interface SavedDesignRepository extends JpaRepository<SavedDesign, UUID> {
  List<SavedDesign> findByUserIdOrderByUpdatedAtDesc(UUID userId);
  List<SavedDesign> findByStatusOrderByUsesDescUpdatedAtDesc(String status);
  List<SavedDesign> findByStatusOrderByUpdatedAtDesc(String status);
  long countByUserId(UUID userId);
  /** How many designs each user keeps: [userId, count]. */
  @Query("select d.userId, count(d) from SavedDesign d group by d.userId") List<Object[]> countPerUser();
  @Transactional @Modifying @Query("update SavedDesign d set d.uses = d.uses + 1 where d.id = :id and d.status = 'published'")
  int countUse(@Param("id") UUID id);
}
