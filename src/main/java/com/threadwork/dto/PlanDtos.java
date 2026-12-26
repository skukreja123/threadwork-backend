package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
public final class PlanDtos {
  private PlanDtos() {}
  /** used so far and the most allowed; limit is null when there is no limit. */
  public record Usage(int used, Integer limit) {}
  /** What the signed-in user's plan allows and how much is used: AI pictures this month, designs kept now. */
  public record PlanView(String plan, @JsonProperty("pro_until") Instant proUntil, Usage ai, Usage designs, Usage clean) {}
  /** The answer before saving an image: clean (no mark) or not, and how many clean ones are left (null: no limit). */
  public record CleanImage(boolean clean, Integer left) {}
  /** Admin: give Pro for some months, from today or from when the current Pro ends. */
  public record GrantRequest(@Min(value = 1, message = "Give at least 1 month") @Max(value = 24, message = "Give at most 24 months at a time") int months,
                             @Size(max = 200, message = "Keep the note under 200 characters") String note) {}
  /**
   * Public: what each plan costs and allows, and where to send the money (empty when not set yet).
   * The limits come from the server's settings; the price and payment details from the admin portal.
   */
  public record PlansInfo(@JsonProperty("pro_price") int proPrice,
                          @JsonProperty("free_ai") int freeAi, @JsonProperty("pro_ai") int proAi,
                          @JsonProperty("free_designs") int freeDesigns, @JsonProperty("pro_designs") int proDesigns,
                          @JsonProperty("free_clean_images") int freeCleanImages,
                          String jazzcash, String easypaisa, @JsonProperty("pay_name") String payName) {}
  /** Admin: the Pro price in rupees a month, and the numbers customers send money to (blank to hide one). */
  public record PlanSettingsRequest(
      @Min(value = 50, message = "The price must be at least Rs. 50") @Max(value = 100000, message = "The price must be at most Rs. 100,000") int proPrice,
      @Size(max = 20, message = "Keep the JazzCash number under 20 characters") @Pattern(regexp = "^[0-9 +-]*$", message = "The JazzCash number can only have digits, spaces, + and -") String jazzcash,
      @Size(max = 20, message = "Keep the Easypaisa number under 20 characters") @Pattern(regexp = "^[0-9 +-]*$", message = "The Easypaisa number can only have digits, spaces, + and -") String easypaisa,
      @Size(max = 60, message = "Keep the name under 60 characters") String payName) {}
  public record GrantView(int months, @JsonProperty("pro_until") Instant proUntil, String note, @JsonProperty("created_at") Instant createdAt) {}
}
