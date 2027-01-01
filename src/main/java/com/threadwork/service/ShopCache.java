package com.threadwork.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * What every visitor asks for and the admin rarely changes (the shop's products, popular picks, plan prices, the
 * published gallery), kept in memory so each page view doesn't go to the database. An admin change clears its entry
 * once it is saved, so edits show at once; every entry also expires after a while, in case something else changed
 * the database.
 */
@Component
public class ShopCache {
  public static final String PRODUCTS = "products", PICKS = "picks", PLANS = "plans", GALLERY = "gallery";
  static final Duration TTL = Duration.ofMinutes(10);

  private record Entry(Object value, long at) {}
  private final Map<String, Entry> entries = new ConcurrentHashMap<>();
  private final LongSupplier clock;

  public ShopCache() { this(System::currentTimeMillis); }
  ShopCache(LongSupplier clock) { this.clock = clock; }

  /** The kept value, or a fresh one from load (kept for next time). Values must not be changed by the caller. */
  @SuppressWarnings("unchecked")
  public <T> T get(String key, Supplier<T> load) {
    long now = clock.getAsLong();
    Entry e = entries.get(key);
    if (e != null && now - e.at() < TTL.toMillis()) return (T) e.value();
    T v = load.get();
    if (v != null) entries.put(key, new Entry(v, now));
    return v;
  }

  /** Forget these entries once the current change is saved (at once when there's no transaction). */
  public void clear(String... keys) {
    Runnable drop = () -> { for (String k : keys) entries.remove(k); };
    if (TransactionSynchronizationManager.isSynchronizationActive())
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override public void afterCommit() { drop.run(); }
      });
    else drop.run();
    // also now: a reader during the save would otherwise keep the old value until it expires
    drop.run();
  }

  /** The cache when Spring gave one, or a pass-through (services built by hand in tests). */
  public static <T> T through(ShopCache c, String key, Supplier<T> load) { return c == null ? load.get() : c.get(key, load); }
  public static void clear(ShopCache c, String... keys) { if (c != null) c.clear(keys); }
}
