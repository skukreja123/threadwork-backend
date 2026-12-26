package com.threadwork.model;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;
/** One time an admin gave Pro (months > 0) or took it away (months = 0), with a note such as the payment reference. */
@Entity @Table(name = "pro_grants") @Getter @Setter @NoArgsConstructor
public class ProGrant {
  @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
  @Column(name = "user_id", nullable = false) private UUID userId;
  @Column(nullable = false) private int months;
  @Column(name = "pro_until") private Instant proUntil;
  private String note;
  @Column(name = "granted_by") private UUID grantedBy;
  @Column(name = "created_at", insertable = false, updatable = false) private Instant createdAt;
}
