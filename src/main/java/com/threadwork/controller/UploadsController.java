package com.threadwork.controller;
import com.threadwork.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import java.util.concurrent.TimeUnit;
/**
 * Serves a picture at /uploads/<uuid>.<ext>, from Supabase Storage or the uploads folder (see FileStorageService).
 * Names are new UUIDs and never change, so browsers may keep them for a year.
 */
@RestController @RequiredArgsConstructor
public class UploadsController {
  private final FileStorageService storage;
  @GetMapping("/uploads/{name:.+}")
  public ResponseEntity<byte[]> get(@PathVariable String name) {
    FileStorageService.Stored f = storage.read(name);
    if (f == null) return ResponseEntity.notFound().build();
    return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.type()))
      .cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable()).body(f.data());
  }
}
