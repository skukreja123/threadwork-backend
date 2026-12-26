package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.threadwork.model.Role;
import com.threadwork.model.User;
import com.threadwork.service.PlanService;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
public final class UserDtos {
  private UserDtos() {}
  /** plan is "free" or "pro" right now; ai_used counts this month's AI pictures; designs is how many they keep. */
  public record AdminUserView(UUID id, String name, String email, Role role, String plan, @JsonProperty("pro_until") Instant proUntil,
                              @JsonProperty("ai_used") int aiUsed, long designs, @JsonProperty("created_at") Instant createdAt) {
    public static AdminUserView from(User u, long designs) {
      return new AdminUserView(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.currentPlan(), u.getProUntil(),
          PlanService.aiUsed(u), designs, u.getCreatedAt());
    }
  }
  public record RoleRequest(@NotNull Role role) {}
}
