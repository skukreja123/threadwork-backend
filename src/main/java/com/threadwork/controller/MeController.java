package com.threadwork.controller;
import com.threadwork.dto.PlanDtos.*;
import com.threadwork.security.AuthUser;
import com.threadwork.service.PlanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
/**
 * Plans: the signed-in user's plan and how much is used (/api/me/plan), what each plan costs and allows (public,
 * /api/plans), and the admin's price and payment settings (/api/admin/plans).
 */
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class MeController {
  private final PlanService plans;
  @GetMapping("/me/plan") public PlanView plan(@AuthenticationPrincipal AuthUser u) { return plans.mine(u.id()); }
  @GetMapping("/plans") public PlansInfo info() { return plans.info(); }
  /** Before saving or sharing an image: whether it may be clean (no Naqsh mark); counts it on the free plan. */
  @PostMapping("/me/clean-image") public CleanImage cleanImage(@AuthenticationPrincipal AuthUser u) { return plans.useCleanImage(u.id()); }
  @PutMapping("/admin/plans") public PlansInfo update(@Valid @RequestBody PlanSettingsRequest r) { return plans.updateSettings(r); }
}
