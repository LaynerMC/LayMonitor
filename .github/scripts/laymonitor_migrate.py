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
        or name in {"web.toml", "web.json", "web.yml", "web.yaml"}
        or any(token in name for token in ("webcontroller", "webhost", "webmetrics", "webmetric", "commandweb", "modwebhost", "proxywebhost"))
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

# Remove the web-server runtime dependency from every Gradle script.
for path in PROJECT.rglob("*.gradle"):
    try:
        text = path.read_text(encoding="utf-8")
    except UnicodeDecodeError:
        continue
    lines = text.splitlines(keepends=True)
    filtered = [line for line in lines if "io.javalin:javalin" not in line]
    if filtered != lines:
        path.write_text("".join(filtered), encoding="utf-8")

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
