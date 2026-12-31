package art.arcane.laymonitor.localization;

import art.arcane.laymonitor.platform.PlatformKind;
import art.arcane.laymonitor.platform.LayMonitorPlatform;
import art.arcane.laymonitor.platform.LayMonitorPlatforms;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class OwnerWordingTest {
  @AfterEach
  void unbind() {
    LayMonitorPlatforms.unbind();
  }

  @Test
  void languageKeepsPluginWordingOffMods() {
    LayMonitorPlatforms.bind(platform(PlatformKind.BUKKIT));
    Assertions.assertEquals("Manage community Plugin API metric packs", LayMonitorLanguage.owned("Manage community Plugin API metric packs"));
  }

  @Test
  void languageUsesModWordingOnMods() {
    LayMonitorPlatforms.bind(platform(PlatformKind.MODDED));
    Assertions.assertEquals("Manage community Mod API metric packs", LayMonitorLanguage.owned("Manage community Plugin API metric packs"));
  }

  private static LayMonitorPlatform platform(PlatformKind kind) {
    LayMonitorPlatform platform = Mockito.mock(LayMonitorPlatform.class, Mockito.CALLS_REAL_METHODS);
    Mockito.doReturn(kind).when(platform).kind();
    return platform;
  }
  @Test
  void rewritesBukkitAsTheServer() {
    Assertions.assertEquals("Tasks waiting in the server scheduler across all mods.",
        OwnerWording.forMods("Tasks waiting in the Bukkit scheduler across all plugins."));
    Assertions.assertEquals("One tick lets the server finish adding the item entity.",
        OwnerWording.forMods("One tick lets Bukkit finish adding the item entity."));
    Assertions.assertEquals("bukkit-pending-tasks", OwnerWording.forMods("bukkit-pending-tasks"));
  }

  @Test
  void rewritesWordsInEveryCase() {
    Assertions.assertEquals("Manage community Mod API metric packs", OwnerWording.forMods("Manage community Plugin API metric packs"));
    Assertions.assertEquals("&bMod API Packs ({count})&r", OwnerWording.forMods("&bPlugin API Packs ({count})&r"));
    Assertions.assertEquals("Mod Costs", OwnerWording.forMods("Plugin Costs"));
    Assertions.assertEquals("MOD", OwnerWording.forMods("PLUGIN"));
    Assertions.assertEquals("Cross-mod integration status", OwnerWording.forMods("Cross-plugin integration status"));
    Assertions.assertEquals("Language {locale} is not available for every selected mod.",
        OwnerWording.forMods("Language {locale} is not available for every selected plugin."));
    Assertions.assertEquals("all Volmit mods", OwnerWording.forMods("all Volmit plugins"));
  }

  @Test
  void keepsIdentifiersAndPlaceholders() {
    Assertions.assertEquals("/laymonitor plugin-api status", OwnerWording.forMods("/laymonitor plugin-api status"));
    Assertions.assertEquals("{plugin}: your language is now {locale}.", OwnerWording.forMods("{plugin}: your language is now {locale}."));
    Assertions.assertEquals("<plugin> plugin.yml plugins/LayMonitor plugin_api",
        OwnerWording.forMods("<plugin> plugin.yml plugins/LayMonitor plugin_api"));
    Assertions.assertEquals("laymonitor.plugin-api/v1 targetPlugin pluginId", OwnerWording.forMods("laymonitor.plugin-api/v1 targetPlugin pluginId"));
  }

  @Test
  void leavesTextWithoutPluginUntouched() {
    String text = "Show loaded packs";
    Assertions.assertSame(text, OwnerWording.forMods(text));
    Assertions.assertNull(OwnerWording.forMods(null));
    Assertions.assertEquals("", OwnerWording.forMods(""));
  }
}
