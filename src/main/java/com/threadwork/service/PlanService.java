package com.threadwork.service;
import com.threadwork.dto.PlanDtos.*;
import com.threadwork.exception.ApiException;
import com.threadwork.model.ProGrant;
import com.threadwork.model.Role;
import com.threadwork.model.User;
import com.threadwork.repository.ProGrantRepository;
import com.threadwork.repository.SavedDesignRepository;
import com.threadwork.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

/**
 * The free plan and Naqsh Pro: how many AI pictures a month and how many saved designs each may have.
 * Pro is sold by hand for now: the customer pays and an admin gives Pro for some months (each time is recorded).
 * The shop's own staff and admins have no limits.
 */
@Service @RequiredArgsConstructor
public class PlanService {
  public static final ZoneId ZONE = ZoneId.of("Asia/Karachi");
  private final UserRepository users;
  private final SavedDesignRepository designs;
  private final ProGrantRepository grants;
  @Value("${app.free-ai-per-month:10}") private int freeAi;
  @Value("${app.pro-ai-per-month:100}") private int proAi;
  @Value("${app.free-designs:10}") private int freeDesigns;
  @Value("${app.pro-designs:100}") private int proDesigns;

  /** The month the AI allowance counts, e.g. "2026-12". */
  public static String month() { return YearMonth.now(ZONE).toString(); }
  private static boolean shop(User u) { return u.getRole() == Role.admin || u.getRole() == Role.staff; }
  /** null: no limit. */
  public Integer aiLimit(User u) { return shop(u) ? null : u.isPro() ? proAi : freeAi; }
  public Integer designLimit(User u) { return shop(u) ? null : u.isPro() ? proDesigns : freeDesigns; }
  public static int aiUsed(User u) { return month().equals(u.getAiMonth()) ? u.getAiUsed() : 0; }

  public User user(UUID id) { return users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Log in first")); }

  @Transactional(readOnly = true) public PlanView mine(UUID userId) {
    User u = user(userId);
    return new PlanView(u.currentPlan(), u.getProUntil(), new Usage(aiUsed(u), aiLimit(u)),
        new Usage((int) designs.countByUserId(u.getId()), designLimit(u)));
  }

  /** Before saving one more design: refuses when the plan's designs are used up (402 on the free plan, to offer Pro). */
  public void checkCanSaveDesign(UUID userId) {
    User u = user(userId);
    Integer limit = designLimit(u);
    if (limit == null || designs.countByUserId(userId) < limit) return;
    if (u.isPro()) throw new ApiException(HttpStatus.BAD_REQUEST, "You can keep up to " + limit + " designs. Delete one to save another.");
    throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "Free accounts can keep " + limit + " designs. Delete one, or get Naqsh Pro to keep up to " + proDesigns + ".");
  }

  /** Gives Pro for some months: added after the current Pro if it hasn't ended yet, otherwise from now. */
  @Transactional public User grant(UUID adminId, UUID userId, GrantRequest r) {
    User u = users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    ZonedDateTime from = (u.isPro() ? u.getProUntil() : Instant.now()).atZone(ZONE);
    u.setProUntil(from.plusMonths(r.months()).toInstant());
    u.setPlan("pro");
    record(adminId, u, r.months(), r.note());
    return u;
  }
  /** Takes Pro away now (for example a refund or a mistake). */
  @Transactional public User revoke(UUID adminId, UUID userId) {
    User u = users.findById(userId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    u.setProUntil(null);
    u.setPlan("free");
    record(adminId, u, 0, "Pro taken away");
    return u;
  }
  @Transactional(readOnly = true) public List<GrantView> history(UUID userId) {
    return grants.findTop20ByUserIdOrderByCreatedAtDesc(userId).stream()
        .map(g -> new GrantView(g.getMonths(), g.getProUntil(), g.getNote(), g.getCreatedAt())).toList();
  }
  private void record(UUID adminId, User u, int months, String note) {
    ProGrant g = new ProGrant();
    g.setUserId(u.getId());
    g.setMonths(months);
    g.setProUntil(u.getProUntil());
    g.setNote(note == null || note.isBlank() ? null : note.trim());
    g.setGrantedBy(adminId);
    grants.save(g);
  }
}
