package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.threadwork.model.Role;
import com.threadwork.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
public final class AuthDtos {
  private AuthDtos() {}
  public record SignupRequest(@NotBlank String name, @NotBlank @Email String email, @NotBlank @Size(min = 8, message = "must be at least 8 characters") String password) {}
  public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
  public record GoogleRequest(@NotBlank String credential) {}
  /** plan is "free" or "pro" right now; pro_until is when Pro ends (empty on the free plan). */
  public record UserView(UUID id, String name, String email, Role role, String plan, @JsonProperty("pro_until") Instant proUntil) {
    public static UserView from(User u) { return new UserView(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.currentPlan(), u.isPro() ? u.getProUntil() : null); }
  }
  public record AuthResponse(String token, UserView user) {}
}
