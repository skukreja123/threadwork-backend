package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
public final class AiUsageDtos {
  private AiUsageDtos() {}
  public record DayCount(LocalDate day, int pictures) {}
  /**
   * Admin: AI pictures drawn today (UTC day) against what Cloudflare's free daily allowance covers, when it resets,
   * and the last 7 days, oldest first. neurons_used is an estimate: pictures × neurons per picture.
   */
  public record AiUsageView(int today, int limit,
                            @JsonProperty("neurons_used") int neuronsUsed,
                            @JsonProperty("neurons_limit") int neuronsLimit,
                            @JsonProperty("neurons_per_picture") int neuronsPerPicture,
                            @JsonProperty("resets_at") Instant resetsAt,
                            List<DayCount> days) {}
}
