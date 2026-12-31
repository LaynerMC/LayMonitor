package art.arcane.laymonitor.core.gui;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.telemetry.WebRevisions;
import art.arcane.laymonitor.model.LayMonitorConfiguration;
import art.arcane.laymonitor.util.project.config.ConfigFileSupport;
import art.arcane.laymonitor.util.project.config.TomlCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class MainConfigEditIsolationTest {
  @TempDir
  Path temporaryDirectory;

  @Test
  void failedBytecodeSettingSaveDoesNotExposeTheUncommittedSetting() throws IOException {
    assertFailedWriteKeepsActiveConfiguration("main.unsafeBytecode", true);
  }

  @Test
  void failedNestedSettingSaveDoesNotMutateActiveCollections() throws IOException {
    assertFailedWriteKeepsActiveConfiguration("main.value.valueMutlipliers", Map.of("DIAMOND", 500.0));
  }

  private void assertFailedWriteKeepsActiveConfiguration(String path, Object value) throws IOException {
    LayMonitor previousPlugin = LayMonitor.instance;
    LayMonitor plugin = mock(LayMonitor.class);
    LayMonitorConfiguration active = new LayMonitorConfiguration();
    File configFile = temporaryDirectory.resolve("laymonitor.toml").toFile();
    AtomicInteger writes = new AtomicInteger();
    when(plugin.getDataFile("laymonitor.toml")).thenReturn(configFile);
    LayMonitor.instance = plugin;
    try (MockedStatic<LayMonitorConfiguration> configuration = mockStatic(LayMonitorConfiguration.class);
         MockedStatic<ConfigFileSupport> files = mockStatic(ConfigFileSupport.class)) {
      configuration.when(LayMonitorConfiguration::get).thenReturn(active);
      configuration.when(LayMonitorConfiguration::reload).thenReturn(false);
      files.when(() -> ConfigFileSupport.writeConfig(any(File.class), anyString())).thenAnswer(invocation -> {
        assertFalse(active.isUnsafeBytecode());
        assertEquals(25.0, active.getValue().getValueMutlipliers().get("DIAMOND"));
        if (writes.getAndIncrement() == 0) {
          LayMonitorConfiguration candidate = TomlCodec.fromToml(invocation.getArgument(1), LayMonitorConfiguration.class);
          if (value instanceof Boolean) {
            assertTrue(candidate.isUnsafeBytecode());
          } else {
            assertEquals(500.0, candidate.getValue().getValueMutlipliers().get("DIAMOND"));
          }
          throw new IOException("Write rejected");
        }
        return null;
      });

      WebRevisions.Snapshot revisionsBefore = WebRevisions.current();
      assertFalse(LayMonitorConfigGUI.applyAndSave(null, path, value));
      assertSame(revisionsBefore, WebRevisions.current(), "a rejected save must not announce a change");
      assertEquals(2, writes.get());
      assertFalse(active.isUnsafeBytecode());
      assertEquals(25.0, active.getValue().getValueMutlipliers().get("DIAMOND"));
    } finally {
      LayMonitor.instance = previousPlugin;
    }
  }
}
