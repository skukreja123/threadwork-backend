package com.threadwork.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;
/** A popular pick: a ready-made picture in the studio. See V11__picks.sql. */
@Entity @Table(name = "picks") @Getter @Setter @NoArgsConstructor
public class Pick {
  @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
  @Column(nullable = false) private String name;
  @Column(nullable = false) private String topic;
  @Column(nullable = false) private String kind;
  @Column(name = "image_url", nullable = false) private String imageUrl;
  @Column(name = "dark_image_url") private String darkImageUrl;
  @Column(nullable = false) private int position;
  @Column(nullable = false) private boolean active = true;
  @Column(name = "created_at", insertable = false, updatable = false) private Instant createdAt;
}
