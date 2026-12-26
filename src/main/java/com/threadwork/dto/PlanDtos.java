package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.Instant;
public final class PlanDtos {
  private PlanDtos() {}
  /** used so far and the most allowed; limit is null when there is no limit. */
  public record Usage(int used, Integer limit) {}
  /** What the signed-in user's plan allows and how much is used: AI pictures this month, designs kept now. */
  public record PlanView(String plan, @JsonProperty("pro_until") Instant proUntil, Usage ai, Usage designs) {}
  /** Admin: give Pro for some months, from today or from when the current Pro ends. */
  public record GrantRequest(@Min(value = 1, message = "Give at least 1 month") @Max(value = 24, message = "Give at most 24 months at a time") int months,
                             @Size(max = 200, message = "Keep the note under 200 characters") String note) {}
  public record GrantView(int months, @JsonProperty("pro_until") Instant proUntil, String note, @JsonProperty("created_at") Instant createdAt) {}
}
