package art.arcane.laymonitor.core.gui;

import art.arcane.laymonitor.client.server.screens.NativeLanguage;
import art.arcane.laymonitor.platform.bukkit.BukkitCommandSender;
import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.controller.ConfigInputController;
import art.arcane.laymonitor.core.controller.EntityController;
import art.arcane.laymonitor.core.controller.FeatureController;
import art.arcane.laymonitor.core.controller.HotloadController;
import art.arcane.laymonitor.core.controller.PlayerController;
import art.arcane.laymonitor.core.controller.SampleController;
import art.arcane.laymonitor.localization.LayMonitorLanguage;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.platform.bukkit.BukkitLanguage;
import art.arcane.laymonitor.util.common.scheduling.J;
import art.arcane.laymonitor.util.plugin.IController;
import art.arcane.laymonitor.util.project.config.ConfigFileSupport;
import art.arcane.laymonitor.util.project.registry.ItemIcons;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

final class BukkitSettingsSource implements SettingsSource {
  static boolean canConfigure(Player player) {
    return player.isOp() || player.hasPermission("laymonitor.configurator");
  }

  @Override
  public boolean canConfigure(UUID viewerId) {
    Player player = Bukkit.getPlayer(viewerId);
    return player != null && canConfigure(player);
  }

  @Override
  public Object mainSettings() {
    return LayMonitorConfiguration.get();
  }

  @Override
  public File mainFile() {
    return LayMonitor.instance.getDataFile("laymonitor.toml");
  }

  @Override
  public boolean reloadMain() {
    boolean loaded = LayMonitorConfiguration.reload();
    if (!loaded || !LayMonitorLanguage.reload()) {
      return false;
    }
    LayMonitor.instance.refreshRuntimeSettings(LayMonitorConfiguration.get());
    J.s(() -> {
      FeatureController featureController = LayMonitor.controller(FeatureController.class);
      if (featureController != null) {
        featureController.reconcileRuntimeMode();
      }
      EntityController entityController = LayMonitor.controller(EntityController.class);
      if (entityController != null) {
        LayMonitorConfiguration.get().getPriority().rebuildPriority();
      }
      PlayerController playerController = LayMonitor.controller(PlayerController.class);
      if (playerController != null) {
        playerController.updateMonitors();
      }
    });
    return true;
  }

  @Override
  public List<CoreSection> coreSections() {
    List<CoreSection> sections = new ArrayList<>();
    if (LayMonitor.instance == null || LayMonitor.instance.getControllerRegistry() == null) {
      return sections;
    }
    for (IController controller : LayMonitor.instance.getControllerRegistry().all()) {
      if (controller != null) {
        sections.add(new CoreSection(
            controller.getId(),
            controller.getName(),
            ItemIcons.material(controller.getIcon()).name().toLowerCase(Locale.ROOT),
            controller
        ));
      }
    }
    return sections;
  }

  @Override
  public boolean reloadCore(String id) {
    IController controller = id == null || id.isBlank() || LayMonitor.instance == null || LayMonitor.instance.getControllerRegistry() == null
        ? null
        : LayMonitor.instance.getControllerRegistry().get(id);
    if (controller == null) {
      return false;
    }
    controller.loadConfiguration();
    if (controller instanceof HotloadController hotloadController) {
      hotloadController.refreshAfterConfigReload();
    }
    if (controller instanceof PlayerController playerController) {
      playerController.updateMonitors();
    }
    return true;
  }

  @Override
  public File dataFile(String category, String fileName) {
    return LayMonitor.instance.getDataFile(category, fileName);
  }

  @Override
  public SampleController samples() {
    return LayMonitor.controller(SampleController.class);
  }

  @Override
  public void afterSamplerReload() {
    PlayerController playerController = LayMonitor.controller(PlayerController.class);
    if (playerController != null) {
      playerController.updateMonitors();
    }
  }

  @Override
  public void writeConfig(File file, String content) throws IOException {
    ConfigFileSupport.writeConfig(file, content);
  }

  @Override
  public void openServerLanguage(UUID viewerId) {
    Player player = Bukkit.getPlayer(viewerId);
    if (player != null && !NativeLanguage.open(new BukkitCommandSender(player), NativeLanguage.SERVER,
        (String[] picked) -> BukkitLanguage.switcher().command(player, picked))) {
      BukkitLanguage.switcher().command(player, new String[]{"server"});
    }
  }

  @Override
  public Optional<SettingsInputSessions> inputSessions() {
    ConfigInputController controller = LayMonitor.controller(ConfigInputController.class);
    return controller == null ? Optional.empty() : Optional.of(controller.sessions());
  }
}
