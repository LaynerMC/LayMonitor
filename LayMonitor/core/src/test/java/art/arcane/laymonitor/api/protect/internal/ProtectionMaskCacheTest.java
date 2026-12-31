package art.arcane.laymonitor.api.protect.internal;

import art.arcane.laymonitor.api.protect.LayMonitorOperation;
import art.arcane.laymonitor.api.protect.LayMonitorOperations;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class ProtectionMaskCacheTest {

  @Test
  void missingEntryReturnsTheFallback() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    Assertions.assertNull(cache.get(UUID.randomUUID()));
    Assertions.assertEquals(-1, cache.maskOr(UUID.randomUUID(), -1));
  }

  @Test
  void nullIdIsToleratedEverywhere() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    cache.put(null, LayMonitorOperations.all(), "x", 0L);
    cache.invalidate(null);
    Assertions.assertNull(cache.get(null));
    Assertions.assertEquals(0, cache.size());
  }

  @Test
  void putThenGetReturnsTheStoredMaskAndOwners() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    UUID id = UUID.randomUUID();
    cache.put(id, LayMonitorOperations.of(LayMonitorOperation.STACK), "adapt", 1000L);

    ProtectionMaskCache.Entry entry = cache.get(id);
    Assertions.assertEquals(LayMonitorOperations.of(LayMonitorOperation.STACK), entry.mask());
    Assertions.assertEquals("adapt", entry.owners());
    Assertions.assertEquals(1000L, entry.hydratedAtMs());
  }

  @Test
  void storedMaskIsSanitizedToKnownOperations() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    UUID id = UUID.randomUUID();
    cache.put(id, -1, null, 0L);
    Assertions.assertEquals(LayMonitorOperations.all(), cache.get(id).mask());
    Assertions.assertEquals("", cache.get(id).owners());
  }

  @Test
  void invalidateRemovesTheEntry() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    UUID id = UUID.randomUUID();
    cache.put(id, LayMonitorOperations.all(), "", 0L);
    cache.invalidate(id);
    Assertions.assertNull(cache.get(id));
  }

  @Test
  void sweepDropsOnlyEntriesOlderThanTheRetention() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    UUID stale = UUID.randomUUID();
    UUID fresh = UUID.randomUUID();
    cache.put(stale, LayMonitorOperations.all(), "", 1_000L);
    cache.put(fresh, LayMonitorOperations.all(), "", 9_000L);

    Assertions.assertEquals(1, cache.sweep(10_000L, 5_000L));
    Assertions.assertNull(cache.get(stale));
    Assertions.assertNotNull(cache.get(fresh));
  }

  @Test
  void sweepOfAnEmptyCacheIsANoOp() {
    Assertions.assertEquals(0, new ProtectionMaskCache().sweep(10_000L, 1L));
  }

  @Test
  void protectedCountIgnoresKnownUnprotectedEntries() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    cache.put(UUID.randomUUID(), LayMonitorOperations.NONE, "", 0L);
    cache.put(UUID.randomUUID(), LayMonitorOperations.of(LayMonitorOperation.TRIM), "", 0L);

    Assertions.assertEquals(2, cache.size());
    Assertions.assertEquals(1, cache.protectedCount());
  }

  @Test
  void clearEmptiesTheCache() {
    ProtectionMaskCache cache = new ProtectionMaskCache();
    cache.put(UUID.randomUUID(), LayMonitorOperations.all(), "", 0L);
    cache.clear();
    Assertions.assertEquals(0, cache.size());
  }
}
