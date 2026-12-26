package com.threadwork.repository;
import com.threadwork.model.ProGrant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
public interface ProGrantRepository extends JpaRepository<ProGrant, UUID> {
  List<ProGrant> findTop20ByUserIdOrderByCreatedAtDesc(UUID userId);
}
