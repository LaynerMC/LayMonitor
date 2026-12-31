package art.arcane.laymonitor.api.protect;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Set;

class LayMonitorOperationsTest {

  @Test
  void theVocabularyIsExactlyTheOperationsLayMonitorConsults() {
    Assertions.assertEquals(
        Set.of(LayMonitorOperation.STACK, LayMonitorOperation.TRIM, LayMonitorOperation.PURGE,
            LayMonitorOperation.SLEEP, LayMonitorOperation.DESPAWN, LayMonitorOperation.SPAWN_CAP),
        Set.of(LayMonitorOperation.values()));
    Assertions.assertEquals(0b111111, LayMonitorOperations.all());
  }

  @Test
  void noneCoversNothing() {
    for (LayMonitorOperation operation : LayMonitorOperation.values()) {
      Assertions.assertFalse(LayMonitorOperations.covers(LayMonitorOperations.NONE, operation));
    }
  }

  @Test
  void allCoversEveryOperation() {
    for (LayMonitorOperation operation : LayMonitorOperation.values()) {
      Assertions.assertTrue(LayMonitorOperations.covers(LayMonitorOperations.all(), operation));
    }
  }

  @Test
  void ofCoversOnlyTheNamedOperations() {
    int mask = LayMonitorOperations.of(LayMonitorOperation.STACK, LayMonitorOperation.SLEEP);
    Assertions.assertTrue(LayMonitorOperations.covers(mask, LayMonitorOperation.STACK));
    Assertions.assertTrue(LayMonitorOperations.covers(mask, LayMonitorOperation.SLEEP));
    Assertions.assertFalse(LayMonitorOperations.covers(mask, LayMonitorOperation.TRIM));
    Assertions.assertFalse(LayMonitorOperations.covers(mask, LayMonitorOperation.PURGE));
  }

  @Test
  void ofIgnoresNullElementsAndNullArrays() {
    Assertions.assertEquals(LayMonitorOperations.NONE, LayMonitorOperations.of((LayMonitorOperation[]) null));
    Assertions.assertEquals(
        LayMonitorOperations.of(LayMonitorOperation.TRIM),
        LayMonitorOperations.of(null, LayMonitorOperation.TRIM, null));
  }

  @Test
  void coversIsFalseForNullOperation() {
    Assertions.assertFalse(LayMonitorOperations.covers(LayMonitorOperations.all(), null));
  }

  @Test
  void expandRoundTripsThroughOf() {
    int mask = LayMonitorOperations.of(LayMonitorOperation.PURGE, LayMonitorOperation.SLEEP, LayMonitorOperation.SPAWN_CAP);
    Set<LayMonitorOperation> expanded = LayMonitorOperations.expand(mask);
    Assertions.assertEquals(
        Set.of(LayMonitorOperation.PURGE, LayMonitorOperation.SLEEP, LayMonitorOperation.SPAWN_CAP),
        expanded);
    Assertions.assertEquals(mask, LayMonitorOperations.of(expanded));
  }

  @Test
  void expandOfNoneIsEmpty() {
    Assertions.assertTrue(LayMonitorOperations.expand(LayMonitorOperations.NONE).isEmpty());
  }

  @Test
  void sanitizeDropsBitsOutsideTheEnum() {
    Assertions.assertEquals(LayMonitorOperations.all(), LayMonitorOperations.sanitize(-1));
    Assertions.assertEquals(LayMonitorOperations.NONE, LayMonitorOperations.sanitize(1 << 30));
  }

  @Property(tries = 200)
  void sanitizeThenExpandThenOfIsIdempotent(@ForAll @IntRange(min = Integer.MIN_VALUE, max = Integer.MAX_VALUE) int raw) {
    int mask = LayMonitorOperations.sanitize(raw);
    Assertions.assertEquals(mask, LayMonitorOperations.of(LayMonitorOperations.expand(mask)));
  }
}
