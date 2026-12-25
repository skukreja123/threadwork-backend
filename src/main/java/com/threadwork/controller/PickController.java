package com.threadwork.controller;
import com.threadwork.dto.PickDtos.*;
import com.threadwork.service.PickService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
/** Popular picks: the studio reads them, the admin manages them. */
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class PickController {
  private final PickService service;
  @GetMapping("/picks") public List<PickView> shown() { return service.shown(); }
  @GetMapping("/admin/picks") public List<PickView> all() { return service.all(); }
  @PostMapping("/admin/picks") public PickView create(@Valid @RequestBody PickRequest r) { return service.create(r); }
  @PutMapping("/admin/picks/{id}") public PickView update(@PathVariable UUID id, @Valid @RequestBody PickRequest r) { return service.update(id, r); }
  @PostMapping("/admin/picks/{id}/move") public List<PickView> move(@PathVariable UUID id, @Valid @RequestBody MoveRequest r) { return service.move(id, Integer.parseInt(r.by())); }
  @DeleteMapping("/admin/picks/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id) { service.delete(id); }
}
