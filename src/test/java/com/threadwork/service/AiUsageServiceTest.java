package com.threadwork.service;

import com.threadwork.dto.AiUsageDtos.AiUsageView;
import com.threadwork.model.AiUsageDay;
import com.threadwork.repository.AiUsageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** The admin's AI usage bar: today's pictures against Cloudflare's free daily allowance, in UTC days. */
class AiUsageServiceTest {
  AiUsageRepository repo = mock(AiUsageRepository.class);
  AiUsageService usage = new AiUsageService(repo);

  @BeforeEach void setUp() {
    ReflectionTestUtils.setField(usage, "dailyNeurons", 10000);
    ReflectionTestUtils.setField(usage, "neuronsPerPicture", 77);
    // 28 Dec, 23:30 in Pakistan is still 28 Dec in UTC (18:30)
    usage.clock = Clock.fixed(Instant.parse("2026-12-28T18:30:00Z"), ZoneOffset.UTC);
  }

  @Test void countsTodayInUtc() {
    usage.record();
    verify(repo).addOne(LocalDate.of(2026, 12, 28));
  }

  @Test void viewShowsTodayLimitAndResetTime() {
    when(repo.findByDayGreaterThanEqualOrderByDayAsc(LocalDate.of(2026, 12, 22)))
        .thenReturn(List.of(new AiUsageDay(LocalDate.of(2026, 12, 24), 40), new AiUsageDay(LocalDate.of(2026, 12, 28), 13)));
    AiUsageView v = usage.view();
    assertThat(v.today()).isEqualTo(13);
    assertThat(v.limit()).isEqualTo(129); // 10,000 / 77
    assertThat(v.neuronsUsed()).isEqualTo(1001);
    assertThat(v.resetsAt()).isEqualTo(Instant.parse("2026-12-29T00:00:00Z")); // 5 AM in Pakistan
    assertThat(v.days()).hasSize(7);
    assertThat(v.days().get(0).day()).isEqualTo(LocalDate.of(2026, 12, 22));
    assertThat(v.days().get(2).pictures()).isEqualTo(40);
    assertThat(v.days().get(1).pictures()).isZero(); // days with no pictures still show
    assertThat(v.days().get(6).pictures()).isEqualTo(13);
  }

  @Test void emptyDayIsZero() {
    when(repo.findByDayGreaterThanEqualOrderByDayAsc(any())).thenReturn(List.of());
    assertThat(usage.view().today()).isZero();
  }
}
