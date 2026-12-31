package art.arcane.laymonitor.localization;

import art.arcane.laymonitor.localization.catalog.EnvironmentMessages;
import art.arcane.laymonitor.localization.catalog.RendererMessages;
import art.arcane.laymonitor.localization.catalog.RuntimeMessages;
import art.arcane.volmlib.util.config.TomlCodec;
import art.arcane.volmlib.util.localization.LocaleOverlay;
import art.arcane.volmlib.util.localization.LocalizationCandidate;
import art.arcane.volmlib.util.localization.MessageArgument;
import art.arcane.volmlib.util.localization.PluralSelector;
import com.google.gson.JsonObject;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayMonitorLanguageColorTest {
  private static final MiniMessage MINI_MESSAGE = MiniMessage.builder().strict(true).build();

  @AfterEach
  void restoreEnglish() {
    assertTrue(LayMonitorLanguage.reloadCandidate(LocalizationCandidate.english(
        LayMonitorMessages.catalog(), PluralSelector.oneOther())).applied());
  }

  @Test
  void hotloadValuesKeepMessageTemplatesAndWindowsPathsLiteral() {
    String file = "languages\\en_US.toml";
    String key = "$.runtime.hotload.diff";
    String before = "&cBefore {file} C:\\";
    String after = "<click:run_command:'/stop'><red>After</red></click>";
    Component rendered = LayMonitorLanguage.component(RuntimeMessages.HOTLOAD_DIFF,
        MessageArgument.untrusted("file", file),
        MessageArgument.untrusted("key", key),
        MessageArgument.untrusted("before", before),
        MessageArgument.untrusted("after", after));
    assertEquals("Config hotloaded: [" + file + "] [" + key + "] [" + before + " -> " + after + "]",
        PlainTextComponentSerializer.plainText().serialize(rendered));
    assertTrue(MINI_MESSAGE.serialize(rendered).contains("\\<click:run_command:"));
  }

  @ParameterizedTest
  @CsvSource({
      "&0,black", "&1,dark_blue", "&2,dark_green", "&3,dark_aqua",
      "&4,dark_red", "&5,dark_purple", "&6,gold", "&7,gray",
      "&8,dark_gray", "&9,blue", "&a,green", "&b,aqua",
      "&c,red", "&d,light_purple", "&e,yellow", "&f,white",
      "&k,obfuscated", "&l,bold", "&m,strikethrough", "&n,underlined", "&o,italic"
  })
  void rendersClassicColorsAndDecorations(String code, String tag) throws Exception {
    install(code + "LayMonitor {version}&r");

    assertEquals(MINI_MESSAGE.deserialize("<" + tag + ">LayMonitor 2.0</" + tag + ">").compact(),
        renderVersion("2.0").compact());
  }

  @ParameterizedTest
  @ValueSource(strings = {"&#12ABef", "&x12ABef", "&x&1&2&A&B&e&f", "[12ABef]", "§x§1§2§a§b§e§f"})
  void rendersSupportedRgbColors(String code) throws Exception {
    install(code + "LayMonitor {version}");

    assertEquals(TextColor.color(0x12abef), renderVersion("2.0").color());
    assertEquals("LayMonitor 2.0", LayMonitorLanguage.plain(EnvironmentMessages.LAYMONITOR_VERSION,
        MessageArgument.untrusted("version", "2.0")));
  }

  @Test
  void colorChangesResetDecorationsAndCodesCanRestoreThem() throws Exception {
    install("&3&lHeading &f{version}&3&l end&r");

    assertEquals(MINI_MESSAGE.deserialize(
        "<dark_aqua><bold>Heading </bold></dark_aqua><white>2.0</white>"
            + "<dark_aqua><bold> end</bold></dark_aqua>").compact(), renderVersion("2.0").compact());
  }

  @Test
  void resetRestoresUnformattedText() throws Exception {
    install("&c&lLayMonitor&r {version}");

    assertEquals(MINI_MESSAGE.deserialize("<red><bold>LayMonitor</bold></red> 2.0").compact(),
        renderVersion("2.0").compact());
  }

  @Test
  void untrustedArgumentsCannotInjectLegacyOrMiniMessageFormatting() throws Exception {
    install("&cLayMonitor {version}");
    String version = "&a&#123456[abcdef]<bold>value</bold>";

    assertEquals(Component.text("LayMonitor " + version, TextColor.color(0xff5555)), renderVersion(version));
  }

  @Test
  void storageEntriesPreserveWindowsMountPaths() {
    assertEquals(Component.text(" Mount: C:\\", NamedTextColor.AQUA),
        LayMonitorLanguage.component(EnvironmentMessages.STORAGE_ENTRY,
            MessageArgument.untrusted("value", "Mount: C:\\")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"C:\\", "\\\\server\\share\\", "C:\\\\", "C:\\folder\\file.txt",
      "\\<red>value</red>\\", "\\\\<bold>value</bold>", "\\<unknown>&c[value]\\"})
  void untrustedBackslashesRemainLiteralInBothTemplateFormats(String value) throws Exception {
    for (String template : List.of("&cLayMonitor {version}&r", "<red>LayMonitor {version}</red>")) {
      install(template);

      assertEquals(Component.text("LayMonitor " + value, NamedTextColor.RED), renderVersion(value));
    }
  }

  @Test
  void adjacentArgumentsCannotCombineIntoFormatting() {
    LocaleOverlay overlay = LocaleOverlay.builder("adjacent-arguments", "de_DE")
        .text(EnvironmentMessages.PLATFORM.id(), "&b{version}{platform}&r").build();
    assertTrue(LayMonitorLanguage.reloadCandidate(new LocalizationCandidate(
        LayMonitorMessages.catalog(), List.of(overlay), PluralSelector.oneOther())).applied());

    assertEquals(Component.text("<red>value</red>", NamedTextColor.AQUA),
        LayMonitorLanguage.component(EnvironmentMessages.PLATFORM,
            MessageArgument.untrusted("version", "<red"),
            MessageArgument.untrusted("platform", ">value</red>")));
    assertEquals(Component.text("\\<red>value</red>", NamedTextColor.AQUA),
        LayMonitorLanguage.component(EnvironmentMessages.PLATFORM,
            MessageArgument.untrusted("version", "\\"),
            MessageArgument.untrusted("platform", "<red>value</red>")));
  }

  @Test
  void escapedColorCodesRemainLiteral() throws Exception {
    install("\\&cLayMonitor \\[12ABef]{version}");

    assertEquals(Component.text("&cLayMonitor [12ABef]2.0"), renderVersion("2.0"));
  }

  @Test
  void advancedMiniMessageKeepsItsColorsAndInteractiveEvents() throws Exception {
    String template = "<click:run_command:'/laymonitor help'><hover:show_text:'Details'>"
        + "<red>LayMonitor {version}</red></hover></click>";
    install(template);

    assertEquals(MINI_MESSAGE.deserialize(template.replace("{version}", "2.0")).compact(),
        renderVersion("2.0").compact());
  }

  @Test
  void recognizedMiniMessageDoesNotInterpretMixedLegacyCodes() throws Exception {
    install("<red>&lLayMonitor {version}</red>");

    assertEquals(MINI_MESSAGE.deserialize("<red>&lLayMonitor 2.0</red>"), renderVersion("2.0"));
  }

  @Test
  void malformedMiniMessageStillFailsStrictValidation() {
    assertThrows(IllegalArgumentException.class, () -> parse("<red>LayMonitor {version}"));
    assertThrows(IllegalArgumentException.class, () -> parse("<click:run_command:'{version}'>LayMonitor</click>"));
  }

  @Test
  void rendererValuesKeepColorCodesAndTagsAsPlainText() {
    String value = "&c<red>Offline</red>";
    LocaleOverlay overlay = LocaleOverlay.builder("renderer-text", "de_DE")
        .text(RendererMessages.STATUS_OFFLINE.id(), value).build();
    assertTrue(LayMonitorLanguage.reloadCandidate(new LocalizationCandidate(
        LayMonitorMessages.catalog(), List.of(overlay), PluralSelector.oneOther())).applied());

    assertEquals(value, LayMonitorLanguage.raw(RendererMessages.STATUS_OFFLINE));
    assertEquals(Component.text(value), LayMonitorLanguage.component(RendererMessages.STATUS_OFFLINE));
  }

  private static void install(String template) throws Exception {
    assertTrue(LayMonitorLanguage.reloadCandidate(new LocalizationCandidate(
        LayMonitorMessages.catalog(), List.of(parse(template)), PluralSelector.oneOther())).applied());
  }

  private static LocaleOverlay parse(String template) throws Exception {
    JsonObject messages = new JsonObject();
    messages.addProperty(EnvironmentMessages.LAYMONITOR_VERSION.id(), template);
    return LayMonitorLanguage.parseOverlay("color-test", "de_DE", TomlCodec.toToml(messages));
  }

  private static Component renderVersion(String version) {
    return LayMonitorLanguage.component(EnvironmentMessages.LAYMONITOR_VERSION, MessageArgument.untrusted("version", version));
  }
}
