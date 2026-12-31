package art.arcane.laymonitor.client.server.screens;

import art.arcane.laymonitor.client.protocol.ClientCapabilities;
import art.arcane.laymonitor.client.protocol.ScreenKind;
import art.arcane.laymonitor.platform.MapHubScreen;
import art.arcane.laymonitor.platform.MapHubScreenHost;

import java.util.Objects;
import java.util.UUID;

/**
 * Opens the client's Maps tab where a client can show live renders; the chest hub otherwise. The tab creates maps with
 * {@code MapCreate}, so the hub's own click handler is only used by the chest.
 */
final class NativeMapHubHost implements MapHubScreenHost {
  private final NativeScreens screens;
  private final MapHubScreenHost chest;

  NativeMapHubHost(NativeScreens screens, MapHubScreenHost chest) {
    this.screens = Objects.requireNonNull(screens, "screens");
    this.chest = Objects.requireNonNull(chest, "chest");
  }

  @Override
  public void open(UUID viewerId, MapHubScreen screen, ClickHandler handler) {
    if (!screens.ready(viewerId, ClientCapabilities.MAPS)) {
      chest.open(viewerId, screen, handler);
      return;
    }
    screens.supersede(viewerId);
    if (!screens.show(viewerId, ScreenKind.MAPS, "{}", ClientCapabilities.MAPS)) {
      chest.open(viewerId, screen, handler);
    }
  }

  @Override
  public void close(UUID viewerId) {
    chest.close(viewerId);
  }

  @Override
  public void playPageTurn(UUID viewerId) {
    chest.playPageTurn(viewerId);
  }
}
