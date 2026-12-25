package com.threadwork.controller;
import com.threadwork.dto.DesignDtos.*;
import com.threadwork.security.AuthUser;
import com.threadwork.service.DesignService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class DesignController {
  private final DesignService service;
  // public: the gallery and a published design
  @GetMapping("/designs/gallery") public List<DesignView> gallery(@RequestParam(required = false) String category,
      @RequestParam(required = false) UUID productId, @AuthenticationPrincipal AuthUser u) { return service.gallery(category, productId, u); }
  @GetMapping("/designs/{id}") public DesignView get(@PathVariable UUID id, @AuthenticationPrincipal AuthUser u) { return service.get(id, u); }
  // logged in: one's own designs
  @GetMapping("/designs/mine") public List<DesignView> mine(@AuthenticationPrincipal AuthUser u) { return service.mine(u); }
  @PostMapping("/designs") public DesignView create(@Valid @RequestBody SaveDesignRequest r, @AuthenticationPrincipal AuthUser u) { return service.create(r, u); }
  @PutMapping("/designs/{id}") public DesignView update(@PathVariable UUID id, @Valid @RequestBody SaveDesignRequest r, @AuthenticationPrincipal AuthUser u) { return service.update(id, r, u); }
  @DeleteMapping("/designs/{id}") public void delete(@PathVariable UUID id, @AuthenticationPrincipal AuthUser u) { service.delete(id, u); }
  @PostMapping("/designs/{id}/publish") public DesignView publish(@PathVariable UUID id, @Valid @RequestBody PublishRequest r, @AuthenticationPrincipal AuthUser u) { return service.publish(id, r, u); }
  @PostMapping("/designs/{id}/share-link") public DesignView shareLink(@PathVariable UUID id, @AuthenticationPrincipal AuthUser u) { return service.shareLink(id, u); }
  @PostMapping("/designs/{id}/unpublish") public DesignView unpublish(@PathVariable UUID id, @AuthenticationPrincipal AuthUser u) { return service.unpublish(id, u); }
  // admin: approve, reject, rename, recategorise
  @GetMapping("/admin/designs") public List<DesignView> forReview(@RequestParam(required = false) String status, @AuthenticationPrincipal AuthUser u) { return service.forReview(status, u); }
  @PatchMapping("/admin/designs/{id}") public DesignView review(@PathVariable UUID id, @Valid @RequestBody ReviewRequest r, @AuthenticationPrincipal AuthUser u) { return service.review(id, r, u); }
  @DeleteMapping("/admin/designs/{id}") public void remove(@PathVariable UUID id) { service.remove(id); }
}
