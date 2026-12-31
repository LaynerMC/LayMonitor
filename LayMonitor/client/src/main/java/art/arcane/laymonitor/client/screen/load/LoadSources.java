package art.arcane.laymonitor.client.screen.load;

import art.arcane.laymonitor.client.LayMonitorClient;
import art.arcane.laymonitor.client.data.ApiClient;
import art.arcane.laymonitor.client.data.ClientSession;
import art.arcane.laymonitor.client.data.HudFeed;

import java.time.ZoneId;

/** Where LOAD reads from: the live client in game, a fixture server in tests. */
public record LoadSources(ApiClient api, HudFeed feed, ClientSession session, ZoneId zone) {
  public static LoadSources live() {
    return new LoadSources(LayMonitorClient.api(), LayMonitorClient.feed(), LayMonitorClient.session(), ZoneId.systemDefault());
  }
}
