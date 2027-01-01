package art.arcane.laymonitor.localization;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.localization.catalog.CommandMessages;
import art.arcane.laymonitor.localization.catalog.EnvironmentMessages;
import art.arcane.volmlib.util.localization.LocalizationCandidate;
import art.arcane.volmlib.util.localization.LocaleOverlay;
import art.arcane.volmlib.util.localization.LocalizationSnapshot;
import art.arcane.volmlib.util.localization.PluginLanguageEditor;
import art.arcane.volmlib.util.localization.PluginLanguageService;
import art.arcane.volmlib.util.localization.PluralSelector;
import art.arcane.volmlib.util.localization.TextValue;
import art.arcane.volmlib.util.localization.TomlLanguageEditor;
import art.arcane.volmlib.util.localization.VolmitLocales;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LayMonitorLanguageEditorTest {
  private static byte[] frenchLocale;

  @TempDir
  Path directory;

  private LayMonitor previous;
  private PluginLanguageService languages;
  private PluginLanguageService previousLanguages;
  private String previousActiveLocale;
  private PluginLanguageEditor editor;

  @BeforeAll
  static void readBundledFrenchLocale() throws Exception {
    frenchLocale = LayMonitorLanguageReference.englishCatalog().replace("# LayMonitor — en_US", "# LayMonitor — fr_FR").getBytes(StandardCharsets.UTF_8);
  }

  @BeforeEach
  void prepareEditor() throws Exception {
    previous = LayMonitor.instance;
    previousActiveLocale = LayMonitorLanguage.activeLocale();
    Field activeField = LayMonitorLanguage.class.getDeclaredField("activeLocale");
    activeField.setAccessible(true);
    activeField.set(null, "en_US");
    LayMonitor plugin = mock(LayMonitor.class);
    when(plugin.getDataFolder()).thenReturn(directory.toFile());
    LayMonitor.instance = plugin;
    Files.createDirectories(directory.resolve("languages"));
    Files.write(directory.resolve("languages/fr_FR.toml"), frenchLocale);
    PluginLanguageEditor.Options options = LayMonitorLanguage.editorOptions();
    LocalizationSnapshot english = LocalizationSnapshot.create(
        LocalizationCandidate.english(LayMonitorMessages.catalog(), PluralSelector.oneOther()));
    languages = new PluginLanguageService(new PluginLanguageService.Options(
        directory.resolve("languages/language-preferences.properties"), this::selectableLocales, () -> "en_US", () -> english,
        options.loader()::load, (locale, snapshot) -> {
          throw new AssertionError("Editing must not select a server language");
        }, Logger.getLogger("LayMonitorLanguageEditorTest")));
    editor = new PluginLanguageEditor(languages, options);
    Field serviceField = LayMonitorLanguage.class.getDeclaredField("languageService");
    serviceField.setAccessible(true);
    previousLanguages = (PluginLanguageService) serviceField.get(null);
    serviceField.set(null, languages);
  }

  @AfterEach
  void closeEditor() throws Exception {
    editor.close();
    languages.close();
    Field serviceField = LayMonitorLanguage.class.getDeclaredField("languageService");
    serviceField.setAccessible(true);
    serviceField.set(null, previousLanguages);
    Field activeField = LayMonitorLanguage.class.getDeclaredField("activeLocale");
    activeField.setAccessible(true);
    activeField.set(null, previousActiveLocale);
    LayMonitorLanguage.reloadCandidate(LocalizationCandidate.english(LayMonitorMessages.catalog(), PluralSelector.oneOther()));
    LayMonitor.instance = previous;
  }

  /**
   * Mirrors {@code LayMonitorLanguage.availableLocales()} in production: every locale installed in the
   * language folder is selectable, so administrators can provide locales that are not bundled.
   */
  private Collection<String> selectableLocales() {
    LinkedHashSet<String> locales = new LinkedHashSet<>(VolmitLocales.all());
    try (Stream<Path> children = Files.list(directory.resolve("languages"))) {
      for (Path child : children.toList()) {
        String fileName = child.getFileName().toString();
        if (fileName.endsWith(".toml")) {
          locales.add(fileName.substring(0, fileName.length() - ".toml".length()));
        }
      }
    } catch (IOException unreadable) {
      // Bundled locales remain available.
    }
    return locales;
  }

  @Test
  void savesOneLocaleAndRefreshesItsPersonalSnapshotWithoutSelectingIt() throws Exception {
    UUID player = UUID.randomUUID();
    languages.selectPlayer(player, "fr_FR").get(5, TimeUnit.SECONDS);
    String active = LayMonitorLanguage.activeLocale();
    PluginLanguageEditor.Document original = editor.load("fr_FR").get(5, TimeUnit.SECONDS);
    TextValue value = new TextValue("LayMonitor version {version}");
    editor.save(new PluginLanguageEditor.Edit("fr_FR", EnvironmentMessages.LAYMONITOR_VERSION.id(),
        original.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION), value)).get(5, TimeUnit.SECONDS);

    String saved = Files.readString(directory.resolve("languages/fr_FR.toml"));
    assertTrue(saved.contains("LayMonitor version {version}"));
    String originalHeader = new String(frenchLocale, StandardCharsets.UTF_8).lines()
        .takeWhile(line -> line.startsWith("#")).collect(Collectors.joining("\n"));
    String savedHeader = saved.lines().takeWhile(line -> line.startsWith("#")).collect(Collectors.joining("\n"));
    assertEquals(originalHeader, savedHeader);
    assertEquals(value, LayMonitorLanguage.editorOptions().loader().load("fr_FR").value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertEquals(value, languages.snapshot(player).value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertEquals("fr_FR", languages.playerLocale(player).orElseThrow());
    assertEquals("en_US", languages.defaultLocale());
    assertEquals(active, LayMonitorLanguage.activeLocale());
    assertTrue(Files.isRegularFile(directory.resolve("languages/en_US.toml")));
  }

  @Test
  void invalidMessageLeavesTheLocaleFileIntact() throws Exception {
    PluginLanguageEditor.Document original = editor.load("fr_FR").get(5, TimeUnit.SECONDS);
    editor.save(new PluginLanguageEditor.Edit("fr_FR", EnvironmentMessages.LAYMONITOR_VERSION.id(),
        original.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION), new TextValue("LayMonitor version {version}")))
        .get(5, TimeUnit.SECONDS);
    Path file = directory.resolve("languages/fr_FR.toml");
    byte[] before = Files.readAllBytes(file);
    PluginLanguageEditor.Document saved = editor.load("fr_FR").get(5, TimeUnit.SECONDS);

    assertThrows(ExecutionException.class, () -> editor.save(new PluginLanguageEditor.Edit("fr_FR",
        EnvironmentMessages.LAYMONITOR_VERSION.id(), saved.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION),
        new TextValue("Missing placeholder"))).get(5, TimeUnit.SECONDS));
    assertArrayEquals(before, Files.readAllBytes(file));
  }

  @Test
  void incompleteDownloadedLocaleCanBeEditedWithoutBeingSelected() throws Exception {
    Files.writeString(directory.resolve("languages/fr_FR.toml"), "");
    PluginLanguageEditor.Document original = editor.load("fr_FR").get(5, TimeUnit.SECONDS);
    TextValue value = new TextValue("LayMonitor version {version}");
    PluginLanguageEditor.Document saved = editor.save(new PluginLanguageEditor.Edit("fr_FR", EnvironmentMessages.LAYMONITOR_VERSION.id(),
        original.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION), value)).get(5, TimeUnit.SECONDS);
    assertEquals(value, saved.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertEquals("en_US", languages.defaultLocale());
  }

  @Test
  void selectsAnAdministratorProvidedLocaleWithoutBundlingIt() throws Exception {
    UUID player = UUID.randomUUID();
    Path customLocale = directory.resolve("languages/custom_TEST.toml");
    Files.write(customLocale, frenchLocale);

    languages.selectPlayer(player, "custom_TEST").get(5, TimeUnit.SECONDS);

    assertEquals("custom_TEST", languages.playerLocale(player).orElseThrow());
    assertEquals("en_US", languages.defaultLocale());
    assertTrue(Files.isRegularFile(customLocale));
  }

  @Test
  void selectsPartialPolishForPlayersAndServerWithoutRewritingIt() throws Exception {
    Path polish = directory.resolve("languages/pl_PL.toml");
    String raw = "# Server wording\n\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Wersja LayMonitor {version}\"\n";
    Files.writeString(polish, raw);
    UUID player = UUID.randomUUID();
    languages.selectPlayer(player, "pl_PL").get(5, TimeUnit.SECONDS);

    assertEquals("pl_PL", languages.playerLocale(player).orElseThrow());
    assertEquals(new TextValue("Wersja LayMonitor {version}"), languages.snapshot(player).value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertEquals(CommandMessages.MONITOR_DESCRIPTION.englishValue(), languages.snapshot(player).value(CommandMessages.MONITOR_DESCRIPTION));

    AtomicReference<String> serverLocale = new AtomicReference<>("en_US");
    AtomicReference<LocalizationSnapshot> serverSnapshot = new AtomicReference<>(languages.snapshot());
    try (PluginLanguageService server = new PluginLanguageService(new PluginLanguageService.Options(
        directory.resolve("server-players.properties"), VolmitLocales::all, serverLocale::get, serverSnapshot::get,
        LayMonitorLanguage.editorOptions().loader()::load, (locale, snapshot) -> {
          serverLocale.set(locale);
          serverSnapshot.set(snapshot);
        }, Logger.getLogger("LayMonitorLanguageSelectionTest")))) {
      server.selectDefault("pl_PL").get(5, TimeUnit.SECONDS);

      assertEquals("pl_PL", server.defaultLocale());
      assertEquals(new TextValue("Wersja LayMonitor {version}"), server.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION));
      assertEquals(CommandMessages.MONITOR_DESCRIPTION.englishValue(), server.snapshot().value(CommandMessages.MONITOR_DESCRIPTION));
    }
    assertEquals(raw, Files.readString(polish));
  }

  @Test
  void missingRequiredPlaceholderFallsBackWithoutRewritingTheLocale() throws Exception {
    Path polish = directory.resolve("languages/pl_PL.toml");
    String raw = "\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Wersja LayMonitor\"\n";
    Files.writeString(polish, raw);

    LocalizationSnapshot snapshot = LayMonitorLanguage.editorOptions().loader().load("pl_PL");
    assertEquals(EnvironmentMessages.LAYMONITOR_VERSION.englishValue(), snapshot.value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertEquals(raw, Files.readString(polish));
  }

  @Test
  void countsOnlyTheMessageMissingFromTheEditedCatalog() throws Exception {
    Path french = directory.resolve("languages/fr_FR.toml");
    String raw = TomlLanguageEditor.remove(Files.readString(french), EnvironmentMessages.LAYMONITOR_VERSION.id()).content();
    Files.writeString(french, raw);

    LocalizationSnapshot snapshot = LayMonitorLanguage.editorOptions().loader().load("fr_FR");

    assertEquals(1, LayMonitorLanguage.fallbackEntryCount(snapshot.validation()));
    assertEquals(EnvironmentMessages.LAYMONITOR_VERSION.englishValue(), snapshot.value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertEquals(raw, Files.readString(french));
  }

  @Test
  void createsEnglishDuringInitialLoadWithNoLanguageDirectory() throws Exception {
    Files.delete(directory.resolve("languages/fr_FR.toml"));
    Files.delete(directory.resolve("languages"));

    LayMonitorLanguage.PreparedReload prepared = LayMonitorLanguage.prepareHotload(null, null, "en_US");

    assertEquals(EnvironmentMessages.LAYMONITOR_VERSION.englishValue(), prepared.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertTrue(Files.isRegularFile(directory.resolve("languages/en_US.toml")));
  }

  @Test
  void createsCompleteEnglishWhilePreparingAnotherLocale() throws Exception {
    editor.load("fr_FR").get(5, TimeUnit.SECONDS);

    Path english = directory.resolve("languages/en_US.toml");
    String raw = Files.readString(english);
    LocaleOverlay overlay = LayMonitorLanguage.parseOverlay(english.toString(), "en_US", raw);
    assertTrue(raw.startsWith("# LayMonitor — en_US"));
    assertEquals(LayMonitorMessages.catalog().byId().keySet(), overlay.values().keySet());
    assertEquals(EnvironmentMessages.LAYMONITOR_VERSION.englishValue(), overlay.value(EnvironmentMessages.LAYMONITOR_VERSION.id()));
    try (Stream<Path> children = Files.list(directory.resolve("languages"))) {
      assertEquals(Set.of("en_US.toml", "fr_FR.toml"),
          children.map(path -> path.getFileName().toString()).collect(Collectors.toSet()));
    }
  }

  @Test
  void keepsEnglishEditsAcrossPreparationAndSupportsDirectEditing() throws Exception {
    Path english = directory.resolve("languages/en_US.toml");
    String raw = "# Server wording\n\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Custom LayMonitor {version}\"\n";
    Files.writeString(english, raw);

    PluginLanguageEditor.Document original = editor.load("en_US").get(5, TimeUnit.SECONDS);
    assertEquals(raw, Files.readString(english));
    assertEquals(new TextValue("Custom LayMonitor {version}"), original.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION));
    TextValue edited = new TextValue("Server LayMonitor {version}");
    editor.save(new PluginLanguageEditor.Edit("en_US", EnvironmentMessages.LAYMONITOR_VERSION.id(),
        original.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION), edited)).get(5, TimeUnit.SECONDS);

    byte[] saved = Files.readAllBytes(english);
    assertEquals(edited, editor.load("en_US").get(5, TimeUnit.SECONDS).snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertArrayEquals(saved, Files.readAllBytes(english));
    assertTrue(Files.readString(english).startsWith("# Server wording"));
  }

  @Test
  void preparesHotloadFromDirectLanguageFileWithoutReplacingDisk() throws Exception {
    Path french = directory.resolve("languages/fr_FR.toml");
    String raw = "\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Hotloaded LayMonitor {version}\"\n";
    LayMonitorLanguage.PreparedReload prepared = LayMonitorLanguage.prepareHotload(french.toFile(), raw, "fr_FR");

    assertFalse(prepared.serverDefault());
    assertEquals(new TextValue("Hotloaded LayMonitor {version}"), prepared.snapshot().value(EnvironmentMessages.LAYMONITOR_VERSION));
    assertArrayEquals(frenchLocale, Files.readAllBytes(french));
    assertTrue(LayMonitorLanguage.isLanguageFile(french.toFile()));
    assertFalse(LayMonitorLanguage.isLanguageFile(directory.resolve("languages/nested/fr_FR.toml").toFile()));
    assertFalse(LayMonitorLanguage.isLanguageFile(directory.resolve("languages/language-preferences.properties").toFile()));
  }

  @Test
  void hotloadsPersonalLocaleWithoutChangingTheServerOrReadingNewerDiskContent() throws Exception {
    UUID player = UUID.randomUUID();
    languages.selectPlayer(player, "fr_FR").get(5, TimeUnit.SECONDS);
    LocalizationSnapshot server = LayMonitorLanguage.snapshot();
    Path french = directory.resolve("languages/fr_FR.toml");
    String captured = "\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Captured LayMonitor {version}\"\n";
    LayMonitorLanguage.PreparedReload prepared = LayMonitorLanguage.prepareHotload(french.toFile(), captured, "en_US");
    Files.writeString(french, "\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Newer LayMonitor {version}\"\n");

    assertFalse(prepared.serverDefault());
    assertTrue(LayMonitorLanguage.applyPreparedHotload(prepared));
    assertSame(prepared.snapshot(), languages.snapshot(player));
    assertSame(server, LayMonitorLanguage.snapshot());
    assertEquals("en_US", LayMonitorLanguage.activeLocale());
    assertEquals("fr_FR", languages.playerLocale(player).orElseThrow());
  }

  @Test
  void invalidPersonalLanguageKeepsItsLastGoodSnapshotAcrossServerHotload() throws Exception {
    UUID player = UUID.randomUUID();
    languages.selectPlayer(player, "fr_FR").get(5, TimeUnit.SECONDS);
    LocalizationSnapshot french = languages.snapshot(player);
    Path file = directory.resolve("languages/fr_FR.toml");
    Files.writeString(file, "not valid TOML = [");

    assertThrows(Exception.class, () -> LayMonitorLanguage.prepareHotload(file.toFile(), Files.readString(file), "en_US"));
    LayMonitorLanguage.PreparedReload english = LayMonitorLanguage.prepareHotload(null, null, "en_US");
    assertTrue(LayMonitorLanguage.applyPreparedHotload(english));

    assertSame(french, languages.snapshot(player));
    assertEquals("fr_FR", languages.playerLocale(player).orElseThrow());
    assertSame(english.snapshot(), LayMonitorLanguage.snapshot());
  }

  @Test
  void unrelatedMainConfigChangesKeepTheActiveLocaleWhenItsFileIsUnreadable() throws Exception {
    Path file = directory.resolve("languages/fr_FR.toml");
    LayMonitorLanguage.PreparedReload initial = LayMonitorLanguage.prepareHotload(null, null, "fr_FR");
    assertTrue(LayMonitorLanguage.applyPreparedHotload(initial));
    Files.writeString(file, "not valid TOML = [");

    LayMonitorLanguage.PreparedReload unchanged = LayMonitorLanguage.prepareHotload(null, null, "fr_FR");
    assertSame(initial.snapshot(), unchanged.snapshot());
    assertTrue(LayMonitorLanguage.applyPreparedHotload(unchanged));
    assertSame(initial.snapshot(), LayMonitorLanguage.snapshot());
    assertEquals("fr_FR", LayMonitorLanguage.activeLocale());

    LayMonitorLanguage.PreparedReload english = LayMonitorLanguage.prepareHotload(null, null, "en_US");
    assertTrue(LayMonitorLanguage.applyPreparedHotload(english));
    assertThrows(IllegalArgumentException.class, () -> LayMonitorLanguage.prepareHotload(null, null, "fr_FR"));
    assertSame(english.snapshot(), LayMonitorLanguage.snapshot());
    assertEquals("en_US", LayMonitorLanguage.activeLocale());
  }

  @Test
  void unchangedMainConfigPreparationDoesNotUndoANewerLanguageEdit() throws Exception {
    Path file = directory.resolve("languages/en_US.toml");
    LayMonitorLanguage.PreparedReload mainConfig = LayMonitorLanguage.prepareHotload(null, null, "en_US");
    String raw = "\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Newer English {version}\"\n";
    LayMonitorLanguage.PreparedReload languageEdit = LayMonitorLanguage.prepareHotload(file.toFile(), raw, "en_US");

    assertTrue(LayMonitorLanguage.applyPreparedHotload(languageEdit));
    assertTrue(LayMonitorLanguage.applyPreparedHotload(mainConfig));

    assertSame(languageEdit.snapshot(), LayMonitorLanguage.snapshot());
    assertEquals("en_US", LayMonitorLanguage.activeLocale());
  }

  @Test
  void preparedLocaleFileEditDoesNotUndoANewerServerLanguageSelection() throws Exception {
    Path file = directory.resolve("languages/en_US.toml");
    String raw = "\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Edited English {version}\"\n";
    LayMonitorLanguage.PreparedReload fileEdit = LayMonitorLanguage.prepareHotload(file.toFile(), raw, "en_US");
    LayMonitorLanguage.PreparedReload french = LayMonitorLanguage.prepareHotload(null, null, "fr_FR");

    assertTrue(LayMonitorLanguage.applyPreparedHotload(french));
    assertTrue(LayMonitorLanguage.applyPreparedHotload(fileEdit));

    assertSame(french.snapshot(), LayMonitorLanguage.snapshot());
    assertEquals("fr_FR", LayMonitorLanguage.activeLocale());
  }

  @Test
  void hotloadsExplicitEnglishPreferenceAlongsideTheServerDefault() throws Exception {
    UUID player = UUID.randomUUID();
    languages.selectPlayer(player, "en_US").get(5, TimeUnit.SECONDS);
    Path english = directory.resolve("languages/en_US.toml");
    String raw = "\"" + EnvironmentMessages.LAYMONITOR_VERSION.id() + "\" = \"Edited English {version}\"\n";
    LayMonitorLanguage.PreparedReload prepared = LayMonitorLanguage.prepareHotload(english.toFile(), raw, "en_US");

    assertTrue(LayMonitorLanguage.applyPreparedHotload(prepared));

    assertSame(prepared.snapshot(), LayMonitorLanguage.snapshot());
    assertSame(prepared.snapshot(), languages.snapshot(player));
  }
}
