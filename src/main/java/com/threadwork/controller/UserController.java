package com.threadwork.controller;
import com.threadwork.dto.PlanDtos.*;
import com.threadwork.dto.UserDtos.*;
import com.threadwork.security.AuthUser;
import com.threadwork.service.PlanService;
import com.threadwork.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/admin/users") @RequiredArgsConstructor
public class UserController {
  private final UserService service;
  private final PlanService plans;
  @GetMapping public List<AdminUserView> list() { return service.list(); }
  /** Naqsh Pro by hand: give some months (with a note such as the payment reference), take it away, see the history. */
  @PostMapping("/{id}/pro") public AdminUserView grantPro(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id, @Valid @RequestBody GrantRequest r) { return service.view(plans.grant(me.id(), id, r)); }
  @DeleteMapping("/{id}/pro") public AdminUserView revokePro(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) { return service.view(plans.revoke(me.id(), id)); }
  @GetMapping("/{id}/pro") public List<GrantView> proHistory(@PathVariable UUID id) { return plans.history(id); }
  @PatchMapping("/{id}/role") public AdminUserView role(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id, @Valid @RequestBody RoleRequest r) { return service.changeRole(me.id(), id, r.role()); }
}
