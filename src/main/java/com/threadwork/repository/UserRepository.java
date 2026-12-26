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
  /**
   * Counts one AI picture in this month (a new month starts again at 1). Atomic, so two requests at once cannot
   * push a user past the limit. Returns 0 when this month's limit is reached.
   */
  @Transactional @Modifying(clearAutomatically = true)
  @Query(value = "update users set ai_used = case when ai_month = :month then ai_used + 1 else 1 end, ai_month = :month "
      + "where id = :id and (ai_month is distinct from :month or ai_used < :limit)", nativeQuery = true)
  int incrementAi(@Param("id") UUID id, @Param("month") String month, @Param("limit") int limit);
  /** Counts one clean image (no Naqsh mark) while the account has some left. Returns 0 when they're used up. */
  @Transactional @Modifying(clearAutomatically = true)
  @Query("update User u set u.cleanImages = u.cleanImages + 1 where u.id = :id and u.cleanImages < :limit")
  int useCleanImage(@Param("id") UUID id, @Param("limit") int limit);
  /** Gives one AI picture back, used when drawing it failed. */
  @Transactional @Modifying(clearAutomatically = true)
  @Query(value = "update users set ai_used = ai_used - 1 where id = :id and ai_month = :month and ai_used > 0", nativeQuery = true)
  int refundAi(@Param("id") UUID id, @Param("month") String month);
}
