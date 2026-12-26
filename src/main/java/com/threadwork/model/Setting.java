package com.threadwork.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
/** One setting the admin changes in the portal, such as the Pro price. */
@Entity @Table(name = "settings") @Getter @Setter @NoArgsConstructor
public class Setting {
  @Id private String key;
  @Column(nullable = false) private String value;
  @Column(name = "updated_at", nullable = false) private Instant updatedAt = Instant.now();
  public Setting(String key, String value) { this.key = key; this.value = value; }
}
