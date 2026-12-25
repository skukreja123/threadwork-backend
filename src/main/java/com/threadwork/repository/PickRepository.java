package com.threadwork.repository;
import com.threadwork.model.Pick;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.UUID;
public interface PickRepository extends JpaRepository<Pick, UUID> {
  List<Pick> findByActiveTrueOrderByPositionAscCreatedAtAsc();
  List<Pick> findAllByOrderByPositionAscCreatedAtAsc();
  @Query("select coalesce(max(p.position), 0) from Pick p") int maxPosition();
}
