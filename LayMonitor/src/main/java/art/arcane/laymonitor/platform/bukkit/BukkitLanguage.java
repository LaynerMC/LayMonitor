package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.volmlib.util.director.help.DirectorMiniMenu;
import art.arcane.volmlib.util.localization.BukkitLanguageSwitcher;

/**
 * The Bukkit language menu and {@code /laymonitor language} switcher on top of {@link LayMonitorLanguage}.
 */
public final class BukkitLanguage {
  private static BukkitLanguageSwitcher languageSwitcher;

  private BukkitLanguage() {
  }

  public static boolean initialize() {
    closeSwitcher();
    boolean loaded = LayMonitorLanguage.initialize();
    languageSwitcher = BukkitLanguageSwitcher.register(LayMonitor.instance, LayMonitorLanguage.selections(),
        new BukkitLanguageSwitcher.Options("laymonitor", "laymonitor.use",
            DirectorMiniMenu.Theme.laymonitorBlue(), LayMonitorLanguage.directorResolver(), LayMonitorLanguage.editorOptions(), null,
            LayMonitorLanguage.updateAction(), LayMonitorLanguage.displayNames()));
    return loaded;
  }

  public static void close() {
    closeSwitcher();
    LayMonitorLanguage.close();
  }

  public static BukkitLanguageSwitcher switcher() {
    return languageSwitcher;
  }

  private static void closeSwitcher() {
    if (languageSwitcher != null) {
      languageSwitcher.close();
      languageSwitcher = null;
    }
  }
}
