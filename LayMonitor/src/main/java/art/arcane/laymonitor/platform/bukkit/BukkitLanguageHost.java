package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.platform.LanguageHost;
import art.arcane.laymonitor.util.project.config.ConfigFileSupport;
import art.arcane.laymonitor.util.project.config.ConfigLocalization;
import art.arcane.laymonitor.util.project.config.ConfigLocalizationTypes;
import art.arcane.laymonitor.util.project.config.TomlCodec;
import art.arcane.volmlib.util.io.AtomicFileIO;
import art.arcane.volmlib.util.localization.MessageCatalog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.File;
import java.nio.file.Files;
import java.util.logging.Logger;

public final class BukkitLanguageHost implements LanguageHost {
  @Override
  public String configuredLanguage() {
    return LayMonitorConfiguration.get().getLanguage();
  }

  @Override
  public void persistServerLanguage(String locale) throws Exception {
    File file = LayMonitor.instance.getDataFile("laymonitor.toml");
    JsonObject configuration = ConfigFileSupport.parseToJsonElement(Files.readString(file.toPath()), file).getAsJsonObject();
    configuration.addProperty("language", locale);
    LayMonitorConfiguration next = new Gson().fromJson(configuration, LayMonitorConfiguration.class);
    String raw = TomlCodec.toToml(next, "main-config");
    AtomicFileIO.writeString(file.toPath(), raw);
    LayMonitorConfiguration.applyHotloadSnapshot(next);
    ConfigFileSupport.noteSelfWrite(file, raw);
  }

  @Override
  public void requestLanguageInstall(String locale) {
    LayMonitor.instance.requestLanguageInstall(locale);
  }

  @Override
  public void noteSelfWrite(File file, String content) {
    ConfigFileSupport.noteSelfWrite(file, content);
  }

  @Override
  public Logger logger() {
    return LayMonitor.instance.getLogger();
  }

  @Override
  public void verbose(String message, Throwable failure) {
    LayMonitor.verbose(message, failure);
  }

  @Override
  public void warn(String message, Throwable failure) {
    LayMonitor.warn(message, failure);
  }

  @Override
  public void error(String message) {
    LayMonitor.error(message);
  }

  @Override
  public void addCatalogEntries(MessageCatalog.Builder builder) {
    ConfigLocalization.addTo(builder, ConfigLocalizationTypes.types());
  }
}
