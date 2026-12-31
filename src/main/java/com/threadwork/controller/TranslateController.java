package com.threadwork.controller;
import com.threadwork.dto.TranslateDtos.*;
import com.threadwork.security.AuthUser;
import com.threadwork.service.TranslateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/translate") @RequiredArgsConstructor
public class TranslateController {
  private final TranslateService service;
  @PostMapping public TranslateResult translate(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody TranslateRequest r) {
    return service.translate(u.id(), r.text(), r.to(), r.mode() == null ? "phrase" : r.mode());
  }
}
