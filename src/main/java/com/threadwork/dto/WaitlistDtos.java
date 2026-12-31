package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
public final class WaitlistDtos {
  private WaitlistDtos() {}
  /** website is a trap for bots: people never see it, so a filled one isn't saved. */
  public record JoinRequest(@NotBlank @Size(max = 80) String name, @NotBlank @Size(max = 120) String contact,
                            @NotBlank String wants, @Size(max = 120) String society, String website) {}
  /** place: where this person is in line; founding: within the first spots; already: they had signed up before. */
  public record JoinResult(long place, boolean founding, boolean already, long taken, int total) {}
  public record Count(long taken, int total) {}
  public record WaitlistView(long place, Long id, String name, String contact, String kind, String wants, String society,
                             boolean founding, @JsonProperty("created_at") Instant createdAt) {}
}
