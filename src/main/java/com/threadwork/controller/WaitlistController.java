package com.threadwork.controller;
import com.threadwork.dto.WaitlistDtos.*;
import com.threadwork.service.WaitlistService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
/** The Founding 100: signing up and the count are public; the list is for admins (all of /api/admin is). */
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class WaitlistController {
  private final WaitlistService waitlist;
  @PostMapping("/waitlist") public JoinResult join(@Valid @RequestBody JoinRequest r) { return waitlist.join(r); }
  @GetMapping("/waitlist/count") public Count count() { return waitlist.count(); }
  @GetMapping("/admin/waitlist") public List<WaitlistView> all() { return waitlist.all(); }
}
