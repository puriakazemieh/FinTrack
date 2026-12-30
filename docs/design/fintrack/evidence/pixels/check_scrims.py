"""Compare the predominant RGB in the top inset of each paired overlay capture.

Run after compare.py with the same 1x reference directory. The sample checks
compositing only. No pixels are excluded from the separate whole-frame test.
"""
import argparse
import csv
from pathlib import Path

from PIL import Image


def inset_color(path):
    with Image.open(path) as image:
        # The inset spans the first 24 logical pixels, including system icons.
        inset = image.crop((0, 0, image.width, round(24 * image.width / 390))).convert("RGB")
        return "#%02X%02X%02X" % max(inset.getcolors(inset.width * inset.height))[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reference", type=Path)
    args = parser.parse_args()
    folder = Path(__file__).resolve().parent
    with (folder.parent / "pairs.csv").open() as source:
        paths = {r["frame"]: folder.parents[1] / r["image"] for r in csv.DictReader(source)}
    with (folder / "results.csv").open() as source:
        overlays = [row for row in csv.DictReader(source) if "alpha" in row["effects"].split("+")]
    if len(overlays) != 52:
        parser.error("Run compare.py with effects.json for all 52 overlay frames")
    failures = []
    with (folder / "scrims.csv").open("w", newline="") as output:
        writer = csv.writer(output, lineterminator="\n")
        writer.writerow(["key", "theme", "frame", "reference_inset", "actual_inset", "same_rgb"])
        for row in overlays:
            frame = row["id"]
            expected = inset_color(args.reference / (frame + ".png"))
            actual = inset_color(paths[frame])
            writer.writerow([row["key"], row["theme"], frame, expected, actual, actual == expected])
            if expected != actual:
                failures.append(row["key"] + "-" + row["theme"])
    print(f"Matching inset colors: {len(overlays) - len(failures)}/{len(overlays)}")
    if failures:
        raise SystemExit("Different inset colors: " + ", ".join(failures))


if __name__ == "__main__":
    main()
