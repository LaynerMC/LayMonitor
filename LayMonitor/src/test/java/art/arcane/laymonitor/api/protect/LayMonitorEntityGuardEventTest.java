package art.arcane.laymonitor.api.protect;

import art.arcane.laymonitor.api.event.LayMonitorCancellableEvent;
import art.arcane.laymonitor.api.event.LayMonitorEvent;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LayMonitorEntityGuardEventTest {

  @Test
  void theEventOwnsItsHandlerListAndDoesNotShareLayMonitorEventsList() {
    HandlerList mine = LayMonitorEntityGuardEvent.getHandlerList();

    Assertions.assertNotNull(mine);
    Assertions.assertNotSame(mine, LayMonitorEvent.getHandlerList());
    Assertions.assertNotSame(mine, LayMonitorCancellableEvent.getHandlerList());
  }

  @Test
  void theEventDoesNotExtendLayMonitorsSharedEventBases() {
    Assertions.assertFalse(LayMonitorEvent.class.isAssignableFrom(LayMonitorEntityGuardEvent.class));
    Assertions.assertFalse(LayMonitorCancellableEvent.class.isAssignableFrom(LayMonitorEntityGuardEvent.class));
  }

  @Test
  void instanceHandlersAreTheStaticHandlerList() {
    LayMonitorEntityGuardEvent event = new LayMonitorEntityGuardEvent(
        Mockito.mock(Entity.class), LayMonitorOperation.TRIM, false);
    Assertions.assertSame(LayMonitorEntityGuardEvent.getHandlerList(), event.getHandlers());
  }

  @Test
  void cancellationIsCarriedOnTheEvent() {
    LayMonitorEntityGuardEvent event = new LayMonitorEntityGuardEvent(
        Mockito.mock(Entity.class), LayMonitorOperation.PURGE, false);

    Assertions.assertFalse(event.isCancelled());
    event.setCancelled(true);
    Assertions.assertTrue(event.isCancelled());
    event.setCancelled(false);
    Assertions.assertFalse(event.isCancelled());
  }

  @Test
  void subjectAndOperationAreExposedVerbatim() {
    Entity entity = Mockito.mock(Entity.class);
    LayMonitorEntityGuardEvent event = new LayMonitorEntityGuardEvent(entity, LayMonitorOperation.SLEEP, true);

    Assertions.assertSame(entity, event.getEntity());
    Assertions.assertEquals(LayMonitorOperation.SLEEP, event.getOperation());
    Assertions.assertTrue(event.isAsynchronous());
  }

  @Test
  void theAsyncFlagIsMandatoryAndHonoured() {
    LayMonitorEntityGuardEvent sync = new LayMonitorEntityGuardEvent(
        Mockito.mock(Entity.class), LayMonitorOperation.TRIM, false);
    Assertions.assertFalse(sync.isAsynchronous());
  }

  @Test
  void nullSubjectsAreRejectedAtConstruction() {
    Entity entity = Mockito.mock(Entity.class);
    Assertions.assertThrows(NullPointerException.class,
        () -> new LayMonitorEntityGuardEvent(null, LayMonitorOperation.TRIM, false));
    Assertions.assertThrows(NullPointerException.class,
        () -> new LayMonitorEntityGuardEvent(entity, null, false));
  }
}
