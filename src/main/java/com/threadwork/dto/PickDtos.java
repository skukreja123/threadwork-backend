package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.threadwork.model.Pick;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
public final class PickDtos {
  private PickDtos() {}
  /** The studio's tabs, in order; the website shows the same list. */
  public static final String TOPICS = "Urdu|Desi|Smileys|Cute|Flowers|Sporty|Outdoors|Words|Other";
  /** A picture of ours: an upload, or one of the first picks served from /picks. */
  public static final String PICTURE = "^/(uploads/[0-9a-f-]{36}\\.(jpg|png|webp)|picks/[a-z0-9-]+\\.svg)$";
  public record PickRequest(@NotBlank @Size(max = 40) String name,
    @Pattern(regexp = TOPICS, message = "Choose a topic") String topic,
    @Pattern(regexp = "print|embroidery", message = "Choose print or embroidery") String kind,
    @NotBlank @Pattern(regexp = PICTURE, message = "Upload the picture first") @JsonProperty("image_url") String imageUrl,
    @Pattern(regexp = PICTURE, message = "Upload the dark-fabric picture first") @JsonProperty("dark_image_url") String darkImageUrl,
    Boolean active) {}
  /** Moves a pick up (-1) or down (1) in its topic. */
  public record MoveRequest(@Pattern(regexp = "-1|1") String by) {}
  public record PickView(UUID id, String name, String topic, String kind, @JsonProperty("image_url") String imageUrl,
    @JsonProperty("dark_image_url") String darkImageUrl, int position, boolean active) {
    public static PickView from(Pick p) {
      return new PickView(p.getId(), p.getName(), p.getTopic(), p.getKind(), p.getImageUrl(), p.getDarkImageUrl(), p.getPosition(), p.isActive());
    }
  }
}
