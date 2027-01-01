package com.threadwork.service;

import com.threadwork.dto.ProductDtos.ProductRequest;
import com.threadwork.model.Product;
import com.threadwork.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ShopCacheTest {
  final AtomicLong now = new AtomicLong(1_000_000);
  final ShopCache cache = new ShopCache(now::get);

  @Test void aValueIsLoadedOnceThenKept() {
    AtomicInteger loads = new AtomicInteger();
    for (int i = 0; i < 5; i++) assertThat(cache.get("k", () -> "v" + loads.incrementAndGet())).isEqualTo("v1");
    assertThat(loads).hasValue(1);
  }

  @Test void itExpiresAfterTenMinutes() {
    AtomicInteger loads = new AtomicInteger();
    cache.get("k", loads::incrementAndGet);
    now.addAndGet(ShopCache.TTL.toMillis() - 1);
    cache.get("k", loads::incrementAndGet);
    assertThat(loads).hasValue(1);
    now.addAndGet(2);
    cache.get("k", loads::incrementAndGet);
    assertThat(loads).hasValue(2);
  }

  @Test void clearingMakesTheNextReadFresh() {
    AtomicInteger loads = new AtomicInteger();
    cache.get("a", loads::incrementAndGet);
    cache.get("b", loads::incrementAndGet);
    cache.clear("a");
    cache.get("a", loads::incrementAndGet);
    cache.get("b", loads::incrementAndGet);
    assertThat(loads).hasValue(3); // only "a" was read again
  }

  @Test void theShopsProductsComeFromMemoryUntilTheAdminChangesOne() {
    ProductRepository repo = mock(ProductRepository.class);
    Product p = new Product();
    p.setId(UUID.randomUUID()); p.setName("Polo"); p.setSection("Men"); p.setBase("polo"); p.setPrice(2000); p.setColor("#1b1b1f"); p.setActive(true);
    when(repo.findByActiveTrueOrderByCreatedAtAsc()).thenReturn(List.of(p));
    when(repo.findById(p.getId())).thenReturn(Optional.of(p));
    ProductService svc = new ProductService(repo);
    ReflectionTestUtils.setField(svc, "cache", cache);

    svc.listActive(); svc.listActive(); svc.listActive();
    verify(repo, times(1)).findByActiveTrueOrderByCreatedAtAsc();

    svc.update(p.getId(), new ProductRequest("Polo shirt", "Men", "polo", 2100, "#1b1b1f", true, true, null, null));
    svc.listActive();
    verify(repo, times(2)).findByActiveTrueOrderByCreatedAtAsc();
  }
}
