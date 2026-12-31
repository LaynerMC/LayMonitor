package art.arcane.laymonitor.client.screen;

import art.arcane.laymonitor.client.screen.controls.ControlsPlace;
import art.arcane.laymonitor.client.screen.health.HealthPlace;
import art.arcane.laymonitor.client.screen.load.LoadPlace;
import art.arcane.laymonitor.client.screen.maps.MapsPlace;

import java.util.List;
import java.util.function.Supplier;

/** The console's places in top-bar order; digits 1 to 4 select them in this order. */
public final class Places {
  public static final List<Supplier<Place>> ALL = List.of(HealthPlace::new, LoadPlace::new, MapsPlace::new,
      ControlsPlace::new);

  private Places() {
  }

  /** Lets each place register its listeners and scripted checks; called once from {@code LayMonitorClient.init}. */
  public static void install() {
    HealthPlace.install();
    LoadPlace.install();
    MapsPlace.install();
    ControlsPlace.install();
  }
}
