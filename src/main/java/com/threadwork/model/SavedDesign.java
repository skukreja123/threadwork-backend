package com.threadwork.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;
/** A saved design: someone's own, or a ready design in the gallery. See V10__designs.sql. */
@Entity @Table(name = "designs") @Getter @Setter @NoArgsConstructor
public class SavedDesign {
  @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
  @Column(name = "user_id", nullable = false) private UUID userId;
  @Column(name = "product_id", nullable = false) private UUID productId;
  @Column(nullable = false) private String name;
  private String category;
  @Column(nullable = false) private String color;
  @Column(nullable = false) private String sleeve;
  @Column(nullable = false, columnDefinition = "text") private String data;
  @Column(name = "preview_url") private String previewUrl;
  @Column(nullable = false) private String status = "private";
  @Column(nullable = false) private boolean official;
  @Column(nullable = false) private int uses;
  @Column(nullable = false) private boolean shared; // its owner shared it by link: anyone with the link may open it
  @Column(name = "created_at", insertable = false, updatable = false) private Instant createdAt;
  @Column(name = "updated_at", nullable = false) private Instant updatedAt = Instant.now();
}
