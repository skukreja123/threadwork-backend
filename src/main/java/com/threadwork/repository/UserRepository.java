package com.threadwork.repository;
import com.threadwork.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface UserRepository extends JpaRepository<User, UUID> {
  Optional<User> findByEmail(String email);
  Optional<User> findByGoogleSub(String googleSub);
  boolean existsByEmail(String email);
  List<User> findAllByOrderByCreatedAtDesc();
  /** Atomic, so two requests at once cannot push a user past the plan limit. Returns 0 when the limit is reached. */
  @Transactional @Modifying @Query("update User u set u.aiUsed = u.aiUsed + 1 where u.id = :id and u.aiUsed < :limit")
  int incrementAi(@Param("id") UUID id, @Param("limit") int limit);
  /** Gives one AI picture back, used when drawing it failed. */
  @Transactional @Modifying @Query("update User u set u.aiUsed = u.aiUsed - 1 where u.id = :id and u.aiUsed > 0")
  int refundAi(@Param("id") UUID id);
}
