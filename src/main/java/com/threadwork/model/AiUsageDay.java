package com.threadwork.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;
/** How many AI pictures were drawn on one UTC day. */
@Entity @Table(name = "ai_usage") @Getter @Setter @NoArgsConstructor
public class AiUsageDay {
  @Id private LocalDate day;
  @Column(nullable = false) private int pictures;
  public AiUsageDay(LocalDate day, int pictures) { this.day = day; this.pictures = pictures; }
}
