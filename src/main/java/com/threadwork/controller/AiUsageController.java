package com.threadwork.controller;
import com.threadwork.dto.AiUsageDtos.AiUsageView;
import com.threadwork.service.AiUsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
/** Admin only (all of /api/admin is): how much of today's free AI allowance is used. */
@RestController @RequiredArgsConstructor
public class AiUsageController {
  private final AiUsageService usage;
  @GetMapping("/api/admin/ai-usage") public AiUsageView view() { return usage.view(); }
}
