package com.threadwork.dto;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.threadwork.model.Product;
import com.threadwork.model.SavedDesign;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
public final class DesignDtos {
  private DesignDtos() {}
  /** The gallery's categories; the website shows the same list. */
  public static final String CATEGORIES = "Eid|Birthday|Couples|Team|Quotes|Cute|Other";
  /** data: {"front":[...],"back":[...]}, each picture with src, x, y, size, mode, zone. preview: a JPEG data URL. */
  public record SaveDesignRequest(@NotBlank @Size(max = 60) String name, @NotNull UUID productId, @NotBlank @Size(max = 20) String color,
    @NotNull @Pattern(regexp = "none|short|full") String sleeve, @NotBlank String data, String preview) {}
  public record PublishRequest(@NotNull @Pattern(regexp = CATEGORIES) String category) {}
  public record ReviewRequest(@Pattern(regexp = "published|rejected|private") String status, @Size(max = 60) String name,
    @Pattern(regexp = CATEGORIES) String category) {}
  public record DesignView(UUID id, String name, String category, @JsonProperty("product_id") UUID productId,
    @JsonProperty("product_name") String productName, @JsonProperty("product_base") String productBase,
    String color, String sleeve, String data, @JsonProperty("preview_url") String previewUrl, String status, boolean official,
    int uses, boolean mine, @JsonProperty("updated_at") Instant updatedAt) {
    public static DesignView from(SavedDesign d, Product p, UUID viewer) {
      return new DesignView(d.getId(), d.getName(), d.getCategory(), d.getProductId(), p == null ? null : p.getName(),
        p == null ? null : p.getBase(), d.getColor(), d.getSleeve(), d.getData(), d.getPreviewUrl(), d.getStatus(), d.isOfficial(),
        d.getUses(), viewer != null && viewer.equals(d.getUserId()), d.getUpdatedAt());
    }
  }
}
