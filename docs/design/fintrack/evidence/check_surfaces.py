"""Check explicit surface effects in FinTrack UI source and vector resources.

Run with Python 3. This check covers the app's own styling, not transient
platform or Material effects, bitmap artwork, or runtime user colors.
"""
from pathlib import Path
import re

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
scanned = set()
for module in ("app", "composeApp", "core", "feature-container", "feature-share"):
    for file in (project / module).rglob("*"):
        if file.suffix not in (".kt", ".xml") or "src" not in file.parts or "build" in file.parts:
            continue
        if any("test" in part.lower() for part in file.parent.relative_to(project).parts):
            continue
        scanned.add(file.relative_to(project))
        source = file.read_text()
        if file.name == "AppTheme.kt":
            source = source.replace('"GLASS_DARK"', '""')  # Legacy preference migration
        for name, pattern in patterns.items():
            match = pattern.search(source)
            if match:
                line = source.count("\n", 0, match.start()) + 1
                failures.append(f"{file.relative_to(project)}:{line}: {name} ({match[0]})")
progress = Path(__file__).resolve().parents[1] / "PROGRESS.md"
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
