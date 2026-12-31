package art.arcane.laymonitor.localization;

import art.arcane.laymonitor.localization.catalog.ActionMessages;
import art.arcane.laymonitor.localization.catalog.BenchmarkMessages;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.localization.catalog.ConfigMessages;
import art.arcane.laymonitor.localization.catalog.DevMessages;
import art.arcane.laymonitor.localization.catalog.EnvironmentMessages;
import art.arcane.laymonitor.localization.catalog.GuiMessages;
import art.arcane.laymonitor.localization.catalog.MapMessages;
import art.arcane.laymonitor.localization.catalog.RendererMessages;
import art.arcane.laymonitor.localization.catalog.RuntimeMessages;
import art.arcane.laymonitor.localization.catalog.ShorthandMessages;
import art.arcane.laymonitor.localization.catalog.TaxonomyMessages;
import art.arcane.laymonitor.localization.catalog.TestMessages;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import art.arcane.volmlib.util.director.DirectorMessages;
import art.arcane.volmlib.util.diagnostics.BukkitDebugMessages;
import art.arcane.volmlib.util.localization.BukkitLanguageMessages;
import art.arcane.volmlib.util.localization.MessageCatalog;
import art.arcane.volmlib.util.localization.MessageKey;

public final class LayMonitorMessages {
  private static final MessageCatalog CATALOG = createCatalog();

  private LayMonitorMessages() {
  }

  public static MessageCatalog catalog() {
    return CATALOG;
  }

  public static MessageKey require(String id) {
    return CATALOG.require(id);
  }

  private static MessageCatalog createCatalog() {
    MessageCatalog.Builder builder = MessageCatalog.builder("en_US");
    builder.addAll(DirectorMessages.keys());
    builder.addAll(BukkitLanguageMessages.keys());
    builder.addAll(BukkitDebugMessages.keys());
    ActionMessages.addTo(builder);
    BenchmarkMessages.addTo(builder);
    CommandMessages.addTo(builder);
    ConfigMessages.addTo(builder);
    LayMonitorPlatform platform = LayMonitorPlatforms.getOrNull();
    if (platform != null) {
      platform.languageHost().ifPresent(host -> host.addCatalogEntries(builder));
    }
    DevMessages.addTo(builder);
    EnvironmentMessages.addTo(builder);
    GuiMessages.addTo(builder);
    MapMessages.addTo(builder);
    RendererMessages.addTo(builder);
    RuntimeMessages.addTo(builder);
    ShorthandMessages.addTo(builder);
    TaxonomyMessages.addTo(builder);
    TestMessages.addTo(builder);
    return builder.build();
  }
}
