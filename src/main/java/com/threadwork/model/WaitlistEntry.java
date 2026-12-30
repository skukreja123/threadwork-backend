package com.threadwork.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
/** One sign-up for the Founding 100. Its place in line is its order by id. */
@Entity @Table(name = "waitlist") @Getter @Setter @NoArgsConstructor
public class WaitlistEntry {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @Column(nullable = false) private String name;
  @Column(nullable = false, unique = true) private String contact;
  @Column(nullable = false) private String wants;
  private String society;
  @Column(name = "created_at", insertable = false, updatable = false) private Instant createdAt;
}
