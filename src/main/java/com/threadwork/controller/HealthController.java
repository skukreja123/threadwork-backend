package com.threadwork.controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
/** For the host's health check (Render): answers as soon as the app is up. */
@RestController
public class HealthController {
  @GetMapping("/api/health") public Map<String, Boolean> health() { return Map.of("ok", true); }
}
