#!/usr/bin/env python3
from pathlib import Path
import os
import shutil
import re

ROOT = Path.cwd()
OLD = ROOT / "React"
NEW = ROOT / "LayMonitor"
if OLD.exists() and not NEW.exists():
    OLD.rename(NEW)
PROJECT = NEW if NEW.exists() else OLD
if not PROJECT.exists():
    raise SystemExit("Project directory not found")

removed = []
for path in sorted(PROJECT.rglob("*"), key=lambda p: len(p.parts), reverse=True):
    if not path.is_file():
        continue
    rel = path.relative_to(PROJECT).as_posix()
    name = path.name.lower()
    parts = rel.lower().split("/")
    web_path = (
        "/api/web/" in "/" + rel.lower()
        or "/web/" in "/" + rel.lower()
        or ("/client/server/" in "/" + rel.lower() and "/client/server/screens/" not in "/" + rel.lower())
        or "/telemetry/ws/" in "/" + rel.lower()
        or name in {"web.toml", "web.json", "web.yml", "web.yaml"}
        or "web" in name
        or name in {"apitunnel.java", "apiresponse.java", "clientcontroller.java", "bukkitclientlink.java"}
        or name.startswith(("commandprofiler", "commandnetwork", "commandclient", "commandsnapshot",
                            "commandweb", "profilerownershare"))
    )
    firebase_path = "firebase" in rel.lower() or "react-web" in rel.lower()
    if web_path or firebase_path:
        path.unlink()
        removed.append(rel)

for directory in sorted(PROJECT.rglob("*"), key=lambda p: len(p.parts), reverse=True):
    if directory.is_dir():
        try:
            directory.rmdir()
        except OSError:
            pass

# The proxy companion existed only to publish the removed web/network dashboard.
proxy_module = PROJECT / "proxy"
if proxy_module.exists():
    shutil.rmtree(proxy_module)

client_module = PROJECT / "client"
if client_module.exists():
    shutil.rmtree(client_module)

# Remove Javalin dependencies without deleting surrounding multiline dependency declarations.
def remove_javalin_dependencies(source):
    lines = []
    for line in source.splitlines(keepends=True):
        stripped = line.strip()
        if "io.javalin:javalin" in line:
            if stripped.startswith(("compileOnly(", "implementation(", "testImplementation(", "slim(", "'io.javalin:javalin:")):
                continue
            line = line.replace("'io.javalin:javalin:6.4.0', ", "")
            line = line.replace("'io.javalin:javalin:6.4.0'", "")
        if "'io.javalin': 'javalin'" in line:
            continue
        lines.append(line)
    return "".join(lines)

for path in PROJECT.rglob("*"):
    if path.is_file() and path.suffix.lower() in {".gradle", ".kts"}:
        try:
            original = path.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        updated = remove_javalin_dependencies(original)
        if updated != original:
            path.write_text(updated, encoding="utf-8")

# Remove stale web-only logging policy entries.
for path in PROJECT.rglob("logging-policy-allowlist.txt"):
    lines = path.read_text(encoding="utf-8").splitlines(keepends=True)
    path.write_text("".join(line for line in lines if "RingLogHandler" not in line), encoding="utf-8")

# Rename project identity in source, resources, build logic and documentation.
text_extensions = {
    ".java", ".kt", ".gradle", ".kts", ".properties", ".yml", ".yaml",
    ".json", ".toml", ".xml", ".md", ".txt", ".html", ".css", ".js",
    ".ts", ".cfg", ".pro", ".iml"
}
for path in list(PROJECT.rglob("*")):
    if not path.is_file() or path.suffix.lower() not in text_extensions:
        continue
    try:
        original = path.read_text(encoding="utf-8")
    except (UnicodeDecodeError, OSError):
        continue
    out = []
    for line in original.splitlines(keepends=True):
        # Preserve upstream legal attribution verbatim.
        if "copyright" in line.lower() or "gnu general public license" in line.lower():
            out.append(line)
            continue
        line = line.replace("art.arcane.react", "art.arcane.laymonitor")
        line = line.replace("art/arcane/react", "art/arcane/laymonitor")
        line = line.replace("art.arcane.laymonitor.api.web.", "art.arcane.laymonitor.telemetry.")
        line = line.replace("React", "LayMonitor")
        line = line.replace("react", "laymonitor")
        out.append(line)
    updated = "".join(out)
    updated = updated.replace("VolmitSoftware/LayMonitor", "LaynerMC/LayMonitor")
    updated = updated.replace("languageSourcePath = 'React/", "languageSourcePath = 'LayMonitor/")
    updated = updated.replace("projectGroup=art.arcane.react", "projectGroup=art.arcane.laymonitor")
    if updated != original:
        path.write_text(updated, encoding="utf-8")

# Rename path components and filenames after content/package replacement.
for path in sorted(PROJECT.rglob("*"), key=lambda p: len(p.parts), reverse=True):
    if not path.exists():
        continue
    new_name = path.name.replace("React", "LayMonitor").replace("react", "laymonitor")
    if new_name != path.name:
        target = path.with_name(new_name)
        if target.exists():
            raise SystemExit(f"Path rename collision: {target}")
        path.rename(target)

# Rebuild the plugin descriptor with the new public command and permission namespace.
plugin_yml = PROJECT / "src/main/resources/plugin.yml"
if plugin_yml.exists():
    content = plugin_yml.read_text(encoding="utf-8")
    content = content.replace("aliases: [ re ]", "aliases: [ lm ]")
    content = content.replace("website: VolmitSoftware.com", "website: https://layzone.net")
    plugin_yml.write_text(content, encoding="utf-8")

# Disconnect the optional client UI transport, which depended on the removed web server.
import re
for path in PROJECT.rglob("*"):
    if not path.is_file() or path.suffix.lower() not in text_extensions:
        continue
    try:
        content = path.read_text(encoding="utf-8")
    except (UnicodeDecodeError, OSError):
        continue
    original = content

    if path.name == "BukkitComponentHost.java":
        content = content.replace("import art.arcane.laymonitor.core.controller.WebController;\n",
                                  "import art.arcane.laymonitor.core.gui.LayMonitorConfigGUI;\n")
        content = content.replace("WebController.applyConfigValueOnServerThread(path, value)",
                                  "LayMonitorConfigGUI.applyAndSave(null, path, value)")

    if path.name == "LayMonitorPlatform.java":
        content = content.replace("", "")
        content = re.sub(r"\n  // LayMonitor Web\n.*?\n  // Sampler hosts\n", "\n  // Sampler hosts\n", content, flags=re.S)

    if path.name in {"BukkitLayMonitorPlatform.java", "ModLayMonitorPlatform.java", "ProxyLayMonitorPlatform.java"}:
        content = content.replace("import art.arcane.laymonitor.telemetry.LayMonitorWebServer;\n", "")
        content = content.replace("import art.arcane.laymonitor.core.controller.WebController;\n", "")
        content = re.sub(r"\n  @Override\n  public Optional<LayMonitorWebServer> webServer\(\) \{.*?\n  \}\n", "\n", content, flags=re.S)

    if path.name == "TelemetryController.java":
        content = re.sub(r"\n      @Override\n      public boolean webAvailable\(\) \{.*?\n      \}\n\n      @Override\n      public PublishedMetricStore publishedStore\(\)", 
                         "\n      @Override\n      public PublishedMetricStore publishedStore()", content, flags=re.S)

    if path.name == "SelfTelemetry.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.ws.CoalescingWsChannel;\n", "")
        content = content.replace("history, sampler, publishing, web socket and player activity samplers",
                                  "history, sampler, publishing and player activity samplers")
        content = re.sub(r"\n    boolean webAvailable\(\);\n\n    int activeWebSocketSessions\(\);\n", "\n", content)
        content = re.sub(r"\n    register\(controller, options\(\"laymonitor-websocket-sessions\".*?\n        CoalescingWsChannel::coalescedFrames.*?\n", "\n", content, flags=re.S)

    if path.name == "HotloadController.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.WebConfiguration;\n", "")
        content = content.replace("  private transient File webToml;\n", "")
        content = re.sub(r"\n    if \(webToml == null\) \{\n      webToml = LayMonitor.instance.getDataFile\(\"web.toml\"\);\n    \}\n", "\n", content)
        content = content.replace("    watchedFiles.add(webToml);\n", "")
        content = content.replace("    addIfConfig(files, added, webToml);\n", "")
        content = content.replace(" || \"web.toml\".equals(relative)", "")
        content = re.sub(r"\n        if \(sameFile\(change.file\(\), webToml\)\) \{\n          applied.add\(applyPreparedChange\(runtime, change\)\);\n        \} else \{\n          globalChanges.add\(change\);\n        \}", "\n        globalChanges.add(change);", content)
        content = re.sub(r"\n    if \(sameFile\(file, webToml\)\) \{\n      WebController controller = LayMonitor.controller\(WebController.class\);.*?\n    \}\n", "\n", content, flags=re.S)
        content = re.sub(r"\n    if \(sameFile\(file, webToml\)\) \{\n      return WebConfiguration.class;\n    \}\n", "\n", content)

    content = "\n".join(
        line for line in content.splitlines()
        if not ("import " in line and any(token in line for token in (
            ".WebController;", ".WebConfiguration;", ".LayMonitorWebServer;"
        )))
    ) + ("\n" if content.endswith("\n") else "")
    if content != original:
        path.write_text(content, encoding="utf-8")

# Keep the client-side profiler fixture but remove stale class names from the deleted server package.
for path in PROJECT.rglob("*.json"):
    try:
        content = path.read_text(encoding="utf-8")
    except (UnicodeDecodeError, OSError):
        continue
    content = content.replace("art.arcane.laymonitor.api.web.", "art.arcane.laymonitor.telemetry.")
    content = content.replace("io.javalin.", "org.eclipse.jetty.")
    path.write_text(content, encoding="utf-8")

# Remove references to web-only commands and exporters while retaining local map rendering.
for path in PROJECT.rglob("*"):
    if not path.is_file() or path.suffix.lower() not in text_extensions:
        continue
    try:
        content = path.read_text(encoding="utf-8")
    except (UnicodeDecodeError, OSError):
        continue
    original = content

    if path.name == "settings.gradle":
        content = content.replace("include('core', 'proxy', 'client')", "include('core')")

    if path.name == "build.gradle":
        for fragment in (
            "    implementation(project(':proxy'))",
            "        exclude(project(':proxy'))",
            "evaluationDependsOn(':proxy')",
            "'velocity-plugin.json',",
            "'bungee.yml',",
            "'art/arcane/laymonitor/proxy/velocity/LayMonitorVelocityPlugin.class',",
            "'art/arcane/laymonitor/proxy/bungee/LayMonitorBungeePlugin.class'"
        ):
            content = content.replace(fragment, "")
        content = content.replace(
            "shrinkLibraries.from(project(':proxy').configurations.compileClasspath.filter { File library -> library.isFile() })",
            "shrinkLibraries.from(project(':core').configurations.compileClasspath.filter { File library -> library.isFile() })"
        )
        content = content.replace("pluginPackaging {", """evaluationDependsOn(':core')
pluginPackaging {""")

    if path.name == "CommandLayMonitor.java":
        for field in (
            "  private CommandWeb web;\n",
            "  private CommandNetwork network;\n",
            "  private CommandProfiler profiler;\n",
            "  private CommandSnapshot snapshot;\n",
            "  private CommandClient client;\n"
        ):
            content = content.replace(field, "")
        content = content.replace('aliases = {"re"}', 'aliases = {"lm"}')

    if path.name == "DirectorHosts.java":
        content = content.replace("import java.util.Optional;\n", "")
        content = re.sub(r"\n  public static Optional<LayMonitorWebServer> webServer\(\) \{.*?\n  \}\n", "\n", content, flags=re.S)

    if path.name in {"LayMonitorDirector.java", "DebugDump.java"}:
        content = content.replace(
            "DirectorMiniMenu.Theme.laymonitorBlue()",
            'new DirectorMiniMenu.Theme("#1b64a8", "#14B8A6", "#123f6b", "#1b64a8", "#b8e9e3", "#ff6666", "#a7c9d8", "#818a89")'
        )

    if path.name == "RuntimeTelemetry.java":
        content = re.sub(
            r"\n                @Override\n                public boolean webAvailable\(\) \{\n                    return sources.webAvailable\(\);\n                \}\n\n                @Override\n                public int activeWebSocketSessions\(\) \{\n                    return sources.activeWebSocketSessions\(\);\n                \}\n",
            "\n",
            content
        )

    if path.name == "PluginCostController.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.WebRevisions;\\n", "")
        content = content.replace("    WebRevisions.bump(WebRevisions.Kind.OWNERS);\\n", "")

    if path.name == "HotloadController.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.WebRevisions;\\n", "")
        content = content.replace('    webToml = LayMonitor.instance.getDataFile("web.toml");\\n', "")
        content = content.replace("      bumpWebRevisions(change.file());\\n", "")
        content = re.sub(r"\\n  private void bumpWebRevisions\\(File file\\) \\{.*?\\n  \\}\\n\\n  static void bumpWebRevisionsForAppliedFile\\(File root, File file\\) \\{.*?\\n  \\}\\n",
                         "\\n", content, flags=re.S)

    if path.name == "SelfTelemetryTest.java":
        content = re.sub(r"\\n      @Override\\n      public boolean webAvailable\\(\\) \\{\\n        return true;\\n      \\}\\n\\n      @Override\\n      public int activeWebSocketSessions\\(\\) \\{\\n        return 3;\\n      \\}\\n",
                         "\\n", content)
        content = content.replace("    assertEquals(22, registered.size());", "    assertEquals(20, registered.size());")
        content = content.replace('    assertEquals(3D, sampler(registered, "laymonitor-websocket-sessions").sample());\\n', "")
        content = content.replace('    assertTrue(sampler(registered, "laymonitor-websocket-sessions").isSampleAvailable());\\n', "")
        content = content.replace("    Mockito.verify(samples, Mockito.times(22)).unregisterSampler(Mockito.anyString());",
                                  "    Mockito.verify(samples, Mockito.times(20)).unregisterSampler(Mockito.anyString());")
        content = content.replace("import static org.junit.jupiter.api.Assertions.assertTrue;\\n", "")

    if path.name == "ClientRolesTest.java":
        content = content.replace('    assertEquals(503, ClientLinks.tunnel().request(Set.of(), "client:x", "GET", "/api/v1/summary", new byte[0]).status());\\n', "")

    if path.name == "PluginApiPacks.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.WebRevisions;\n", "")
        content = content.replace("    WebRevisions.bump(WebRevisions.Kind.PACKS);\n", "")
        content = content.replace("      WebRevisions.bump(WebRevisions.Kind.PACKS);\n", "")

    if path.name == "LayMonitorSettingsMenu.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.WebRevisions;\n", "")
        content = content.replace("      WebRevisions.bumpForConfigPath(path);\n", "")

    if path.name == "ClientLinks.java":
        content = content.replace("  private static volatile ApiTunnel tunnel = ApiTunnel.NONE;\n", "")
        content = re.sub(r"\n  public static ApiTunnel tunnel\(\) \{.*?\n  \}\n\n  public static void tunnel\(ApiTunnel value\) \{.*?\n  \}\n", "\n", content, flags=re.S)
        content = content.replace("    tunnel = ApiTunnel.NONE;\n", "")

    if path.name == "ChunkHeatmapRenderer.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.heatmap.ChunkGridExporter;\n", "")
        content = content.replace("import art.arcane.laymonitor.api.rendering.MegamapGrid;\n", "")
        content = content.replace("implements LayMonitorRenderer, ChunkGridExporter", "implements LayMonitorRenderer")
        block = """  @Override
  public String heatmapId() {
    return getId();
  }

  @Override
  public String heatmapLabel() {
    return mapLabel();
  }

  @Override
  public double scoreChunk(HeatmapWorldRef world, int chunkX, int chunkZ) {
    double score = chunkScore(world, chunkX, chunkZ);
    return Double.isFinite(score) ? Math.max(0D, score) : 0D;
  }

  @Override
  public MegamapGrid.MegamapCapability megamapCapability() {
    return MegamapGrid.MegamapCapability.adaptiveWall();
  }

"""
        replacement = """  public double scoreChunk(HeatmapWorldRef world, int chunkX, int chunkZ) {
    double score = chunkScore(world, chunkX, chunkZ);
    return Double.isFinite(score) ? Math.max(0D, score) : 0D;
  }

"""
        content = content.replace(block, replacement)

    if path.name == "FeatureChunkHeatmapBase.java":
        content = content.replace("import art.arcane.laymonitor.telemetry.heatmap.ChunkGridExporter;\n", "")
        content = content.replace("import art.arcane.laymonitor.api.rendering.MegamapGrid;\n", "")
        content = content.replace("implements LayMonitorRenderer, ChunkGridExporter, ChunkHeatmapRenderer.Settings",
                                  "implements LayMonitorRenderer, ChunkHeatmapRenderer.Settings")
        block = """  @Override
  public String heatmapId() {
    return getId();
  }

  @Override
  public String heatmapLabel() {
    return renderer().heatmapLabel();
  }

  @Override
  public double scoreChunk(HeatmapWorldRef world, int chunkX, int chunkZ) {
    return renderer().scoreChunk(world, chunkX, chunkZ);
  }

  @Override
  public MegamapGrid.MegamapCapability megamapCapability() {
    return renderer().megamapCapability();
  }

"""
        content = content.replace(block, "")

    if content != original:
        path.write_text(content, encoding="utf-8")

# Remove inherited Firebase Actions workflows and stale web frontend references.
for path in list((ROOT / ".github").rglob("*")) if (ROOT / ".github").exists() else []:
    if path.is_file() and "firebase" in path.name.lower():
        path.unlink()

readme = ROOT / "README.md"
readme.write_text(
    "# LayMonitor\n\n"
    "LayMonitor is a Minecraft server monitoring plugin maintained by LaynerMC.\n\n"
    "The codebase is derived from the GPL-licensed React project by Arcane Arts (Volmit Software). "
    "Original copyright notices and the GPL license are retained as required.\n\n"
    "## Build\n\n"
    "Requires Java 25. Run the Gradle wrapper from the `LayMonitor` directory:\n\n"
    "```bash\ncd LayMonitor\n./gradlew clean build --no-daemon\n```\n",
    encoding="utf-8"
)

print(f"Removed {len(removed)} web/Firebase files.")
for item in removed:
    print(f"REMOVED {item}")
print(f"Project directory: {PROJECT.name}")
