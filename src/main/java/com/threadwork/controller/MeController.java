package com.threadwork.controller;
import com.threadwork.dto.PlanDtos.PlanView;
import com.threadwork.security.AuthUser;
import com.threadwork.service.PlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
/** The signed-in user's plan and how much of it is used. */
@RestController @RequestMapping("/api/me") @RequiredArgsConstructor
public class MeController {
  private final PlanService plans;
  @GetMapping("/plan") public PlanView plan(@AuthenticationPrincipal AuthUser u) { return plans.mine(u.id()); }
}
