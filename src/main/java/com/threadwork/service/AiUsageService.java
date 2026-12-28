package com.threadwork.service;
import com.threadwork.dto.AiUsageDtos.AiUsageView;
import com.threadwork.dto.AiUsageDtos.DayCount;
import com.threadwork.model.AiUsageDay;
import com.threadwork.repository.AiUsageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
/**
 * Counts the AI pictures drawn each day, so the admin can see how much of Cloudflare's free daily allowance is used.
 * Cloudflare measures in neurons and resets at 00:00 UTC; a 1024×1024 flux-1-schnell picture at 6 steps costs about
 * 4 tiles × 4.8 + 6 steps × 9.6 = 77 neurons. Both numbers are settings, in case Cloudflare's prices change.
 */
@Service @RequiredArgsConstructor
public class AiUsageService {
  private final AiUsageRepository usage;
  @Value("${app.cf-daily-neurons:10000}") private int dailyNeurons;
  @Value("${app.cf-neurons-per-picture:77}") private int neuronsPerPicture;
  Clock clock = Clock.systemUTC();

  LocalDate today() { return LocalDate.now(clock.withZone(ZoneOffset.UTC)); }

  /** One picture was drawn. Called only after Cloudflare answered, so failed attempts aren't counted. */
  public void record() { usage.addOne(today()); }

  public AiUsageView view() {
    LocalDate today = today(), from = today.minusDays(6);
    Map<LocalDate, Integer> byDay = usage.findByDayGreaterThanEqualOrderByDayAsc(from).stream()
        .collect(Collectors.toMap(AiUsageDay::getDay, AiUsageDay::getPictures));
    List<DayCount> days = new ArrayList<>();
    for (LocalDate d = from; !d.isAfter(today); d = d.plusDays(1)) days.add(new DayCount(d, byDay.getOrDefault(d, 0)));
    int n = byDay.getOrDefault(today, 0), per = Math.max(1, neuronsPerPicture);
    return new AiUsageView(n, dailyNeurons / per, n * per, dailyNeurons, per,
        today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(), days);
  }
}
