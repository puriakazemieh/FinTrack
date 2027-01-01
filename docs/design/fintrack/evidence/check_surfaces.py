"""Check explicit surface effects in FinTrack UI source and vector resources.

Run with Python 3. This check covers the app's own styling, not transient
platform or Material effects, bitmap artwork, or runtime user colors.
"""
from pathlib import Path
import re
import json
import csv

project = Path(__file__).resolve().parents[4]
rules = {
    "legacy theme": r"(?i)\bglass\w*|\w+Glass\w*",
    "gradient": r"(?i)\w*gradient",
    "opacity": r"(?i)(?:\balpha\s*=|\.alpha\s*\(|android:(?:fill|stroke)?alpha=|\bfade(?:in|out)\()",
    "blur": r"(?i)\bblur\b|BlurEffect|RenderEffect",
    "shadow": r"\.shadow\s*\(|shadowElevation\s*=\s*(?!0\b)\d+",
    "translucent color": r"(?i)(?:0x|#)(?!00|ff)[a-f0-9]{8}\b",
}
patterns = {name: re.compile(pattern) for name, pattern in rules.items()}
failures = []
# Only the effects specified in the primary Pen page may be declared, in one file.
design = Path(__file__).resolve().parents[1]
doc = json.loads((design / "FinTrack.pen").read_text())
page = next(node for node in doc["children"] if node["id"] == "OUQwc")
frames = {node["id"]: node for node in page["children"]}


def descendants(node):
    if node["type"] == "ref":
        yield from descendants(frames[node["ref"]])
        return
    yield node
    for child in node.get("children", []):
        yield from descendants(child)


def argb(rgba):
    return "0x" + rgba[-2:] + rgba[1:-2]


scrims = {}
fills = set()
with (design / "screens.csv").open(encoding="utf-8-sig") as source:
    for row in csv.DictReader(source):
        if row["scope"] != "redesign":
            continue
        for theme in ("light", "dark"):
            for node in descendants(frames[row[theme + "_id"]]):
                fill = node.get("fill")
                if isinstance(fill, str) and fill.startswith("$"):
                    fill = doc["variables"][fill[1:]]["value"]
                if isinstance(fill, str) and fill.startswith("#") and len(fill) == 9:
                    name = "filterScrim" if row["key"] == "FILTER" else "sheetScrim"
                    scrims.setdefault(name, set()).add(argb(fill))
                if isinstance(fill, dict) and fill.get("type") == "gradient":
                    if (fill["gradientType"], fill["rotation"], [c["position"] for c in fill["colors"]]) != ("linear", 0, [0, 1]):
                        failures.append(f"Unexpected gradient in {row['key']} {theme}")
                    fills.add(tuple(argb(c["color"]) for c in fill["colors"]))

tokens = project / "core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/surface/DesignEffects.kt"
if set(scrims) != {"filterScrim", "sheetScrim"} or any(len(s) != 1 for s in scrims.values()) or len(fills) != 1:
    raise SystemExit("Review new design effects before accepting UI tokens")
start, end = next(iter(fills))
allowed = [f"val {name} = Color({next(iter(values))})" for name, values in scrims.items()]
allowed.append("val darkFilterScrim = Color(0x80001817)")  # Match the rendered Pen composite on Android.
allowed.append(f"val trendFill = Brush.verticalGradient(listOf(Color({start}), Color({end})))")
scanned = set()
for module in ("app", "composeApp", "core", "feature-container", "feature-share"):
    for file in (project / module).rglob("*"):
        if file.suffix not in (".kt", ".xml") or "src" not in file.parts or "build" in file.parts:
            continue
        if any("test" in part.lower() for part in file.parent.relative_to(project).parts):
            continue
        scanned.add(file.relative_to(project))
        source = file.read_text()
        if file == tokens:
            for declaration in allowed:
                if source.count(declaration) != 1:
                    failures.append(f"Expected exactly one matching declaration: {declaration}")
                source = source.replace(declaration, "", 1)
        if file.name == "AppTheme.kt":
            source = source.replace('"GLASS_DARK"', '""')  # Legacy preference migration
        for name, pattern in patterns.items():
            match = pattern.search(source)
            if match:
                line = source.count("\n", 0, match.start()) + 1
                failures.append(f"{file.relative_to(project)}:{line}: {name} ({match[0]})")
if tokens.relative_to(project) not in scanned:
    failures.append("Missing shared design effects")
progress = design / "PROGRESS.md"
rows = {}
for line in progress.read_text().splitlines():
    if not line.startswith("| `"):
        continue
    cells = line.split("|")
    key = cells[1].strip(" `")
    sources = re.findall(r"`([^`]+\.kt)`", cells[4])
    if not sources or any(Path(source) not in scanned for source in sources):
        failures.append(f"{key}: source mapping not covered by scan")
    rows[key] = sources
if len(rows) != 108:
    failures.append(f"Expected 108 screen mappings, found {len(rows)}")
if failures:
    raise SystemExit("\n".join(failures))
print(f"Checked {len(scanned)} Kotlin and XML files for explicit surface effects, including {len(rows)} screen mappings")
