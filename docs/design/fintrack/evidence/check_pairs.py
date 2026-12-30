"""Audit captured theme pairs against the actual Pen frame IDs and background tokens.

Run from the checkout with Python 3 and Pillow. This checks file integrity and
palette evidence, not visual parity, navigation or financial behavior.
"""
import csv
import hashlib
import json
import re
from collections import defaultdict
from pathlib import Path

from PIL import Image, ImageColor

root = Path(__file__).resolve().parents[1]
design = json.loads((root / "FinTrack.pen").read_text())
page = next(node for node in design["children"] if node["id"] == "OUQwc")
frames = {node["id"]: node for node in page["children"]}
table = {line.split("`")[1]: line.split("|")
         for line in (root / "PROGRESS.md").read_text().splitlines() if line.startswith("| `")}
seen = defaultdict(list)
missing = []
output = []
with (root / "screens.csv").open(encoding="utf-8-sig") as source:
    for row in csv.DictReader(source):
        if row["scope"] != "redesign":
            continue
        key = row["key"]
        cells = table[key]
        if "در حال پیاده" in cells[3]:
            missing.append(key)
            continue
        for mode, cell in zip(("light", "dark"), cells[5:7]):
            frame = frames[row[mode + "_id"]]
            fill = frame.get("fill")
            if isinstance(fill, str) and fill.startswith("$"):
                fill = design["variables"][fill[1:]]["value"]
            filename = re.search(r"\(([^)]+)\)", cell)[1]
            path = root / filename
            seen[hashlib.sha256(path.read_bytes()).digest()].append(key + mode)
            with Image.open(path) as image:
                rgb = image.convert("RGB")
                colors = rgb.getcolors(500000)
                assert colors and len(colors) > 30, filename
                dominant = max(colors)[1]
                target = ImageColor.getrgb(fill)
                count = next((n for n, c in colors if c == target), 0)
                share = round(100 * count / (image.width * image.height), 2)
                output.append([key, mode, frame["id"], filename, image.width, image.height,
                               fill, "#%02X%02X%02X" % dominant, share])
assert len(output) + 2 * len(missing) == 216
flat = [row for row in output if row[3].startswith("evidence/flat/")]
for key in {row[0] for row in flat}:
    pair = [row for row in flat if row[0] == key]
    assert len(pair) == 2 and pair[0][4:6] == pair[1][4:6], key
    assert all(row[-1] > 0 for row in pair), f"Missing reference background in {key}"
print("Pairs captured after removing effects:", len(flat) // 2)
with (root / "evidence" / "pairs.csv").open("w", newline="") as out:
    writer = csv.writer(out, lineterminator="\n")
    writer.writerow(["key", "theme", "frame", "image", "width", "height",
                     "reference_fill", "dominant_rgb", "reference_fill_percent"])
    writer.writerows(output)
print(len(output) // 2, "pairs. Missing:", *missing)
print("Repeated screenshots:", [keys for keys in seen.values() if len(keys) > 1])
print("Check background (including overlays):", *[row[0]+row[1] for row in output if not row[-1]])

# Compare opaque Material color roles against the same palette the frame uses.
# This tests the token pairs. Text layout and the actual usage of each role need visual inspection.
colors_file = root.parents[2] / "core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/Color.kt"
tokens = dict(re.findall(r"val md_theme_(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)", colors_file.read_text()))


def luminance(rgb):
    channels = [v / 255 for v in ImageColor.getrgb(rgb)]
    linear = [v / 12.92 if v <= .04045 else ((v + .055) / 1.055) ** 2.4 for v in channels]
    return sum(c * weight for c, weight in zip(linear, (.2126, .7152, .0722)))


checks = []
for mode, prefix in (("light", ""), ("dark", "night-")):
    role_map = {"background": "base", "surface": "surface" if prefix else "white",
                "onBackground": "ink", "onSurface": "ink", "primary": "green",
                "secondary": "muted", "error": "red"}
    role_colors = {k: "#" + v for k, v in
                   ((name.removeprefix(mode + "_"), value) for name, value in tokens.items()
                    if name.startswith(mode + "_"))}
    for role, token in role_map.items():
        assert role_colors[role] == design["variables"][prefix + token]["value"], (mode, role)
    for surface, foregrounds in (("background", ("onBackground", "secondary", "primary", "error")),
                                  ("surface", ("onSurface", "secondary", "primary", "error")),
                                  ("primary", ("onPrimary",)), ("error", ("onError",))):
        for foreground in foregrounds:
            a, b = sorted(luminance(role_colors[r]) for r in (surface, foreground))
            ratio = (b + .05) / (a + .05)
            assert ratio >= 4.5, (mode, surface, foreground, ratio)
            checks.append([mode, surface, foreground, role_colors[surface],
                           role_colors[foreground], round(ratio, 3)])
with (root / "evidence" / "contrast.csv").open("w", newline="") as out:
    writer = csv.writer(out, lineterminator="\n")
    writer.writerow(["theme", "surface", "foreground", "surface_rgb", "foreground_rgb", "ratio"])
    writer.writerows(checks)
print("Opaque contrast checks:", len(checks), "minimum", min(row[-1] for row in checks))
