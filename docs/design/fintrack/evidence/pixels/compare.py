"""Measure RGB differences at 1 pixel per logical unit. Keep missing area separate."""
import argparse
import csv
import json
from pathlib import Path
from PIL import Image, ImageChops

evidence = Path(__file__).resolve().parents[1]
design = evidence.parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("reference", type=Path, help="Directory of 1x PNG exports named by frame ID")
parser.add_argument("--output-dir", type=Path, default=evidence / "pixels",
                    help="Write the comparison table and images to a separate directory")
parser.add_argument("--android-captures", type=Path,
                    help="Prefer fresh captures named KEY-THEME.png when available")
parser.add_argument("--proposals", action="store_true",
                    help="Compare P1–P8 separately using the supplied Android captures")
parser.add_argument("--require-exact", action="store_true",
                    help="Exit with status 1 after writing results if any frame differs")
args = parser.parse_args()
reference = args.reference
out = args.output_dir
out.mkdir(parents=True, exist_ok=True)
manifest = reference / "effects.json"
effects = json.loads(manifest.read_text()) if manifest.exists() else {}
def measure(left, right):
    width = min(left.width, right.width)
    height = min(left.height, right.height)
    box = (0, 0, width, height)
    diff = ImageChops.difference(left.crop(box), right.crop(box))
    r, g, b = diff.split()
    histogram = ImageChops.lighter(r, ImageChops.lighter(g, b)).histogram()
    outside = left.width * left.height + right.width * right.height - 2 * width * height
    return diff, sum(histogram), sum(histogram[1:]), outside


with (design / "screens.csv").open(encoding="utf-8-sig") as source:
    screens = list(csv.DictReader(source))
scope = "proposal" if args.proposals else "redesign"
required = [(row["key"], theme, row[theme + "_id"])
            for row in screens if row["scope"] == scope for theme in ("light", "dark")]
if args.proposals:
    if args.android_captures is None or args.output_dir is None or len(required) != 16:
        parser.error("Proposal comparison needs an output directory and 16 input captures")
    jobs = [{"key": key, "theme": theme, "frame": frame, "image": ""}
            for key, theme, frame in required]
else:
    with (evidence / "pairs.csv").open() as source:
        jobs = list(csv.DictReader(source))
    if len(jobs) != 216 or len(required) != 216 or set(required) != {
        (j["key"], j["theme"], j["frame"]) for j in jobs
    }:
        parser.error("Expected both original frame IDs for each of the 108 redesign rows")
results = []
for job in jobs:
    key, mode, frame = (job[k] for k in ("key", "theme", "frame"))
    expected = Image.open(reference / (frame + ".png")).convert("RGB")
    path = design / job["image"]
    capture_source = job["image"]
    if args.android_captures is not None:
        fresh = args.android_captures / f"{key}-{mode}.png"
        if fresh.is_file():
            path = fresh
            capture_source = f"android:{fresh.name}"
        elif args.proposals:
            parser.error(f"Missing proposal capture {fresh}")
    actual = Image.open(path).convert("RGB")
    # FTDesign captures use a density of 2. ImageComposeScene captures use 1.
    density = {1080: 2, 780: 2, 390: 1}[actual.width]
    logical = actual.resize((actual.width // density, actual.height // density), Image.Resampling.BOX)
    # A resized projection helps inspect proportional layout. Never count that as exact.
    projected = logical.resize((390, round(logical.height * 390 / logical.width)), Image.Resampling.LANCZOS)
    if expected.width != 390:
        raise ValueError(f"{frame} needs a 1x export at 390 pixels")
    _, direct, direct_changed, direct_outside = measure(expected, logical)
    diff, total, changed, outside = measure(expected, projected)
    result = "different-size" if logical.size != expected.size else (
        "different-pixels" if direct_changed else "exact"
    )
    results.append([key, mode, frame, expected.height, logical.width, logical.height, projected.height,
                    total, changed, outside, round(100 * changed / total, 3),
                    '+'.join(effects.get(frame, [])), direct, direct_changed, direct_outside, capture_source, result])
    canvas = Image.new("RGB",(1170,max(projected.height,expected.height)), "#bbb")
    canvas.paste(expected,(0,0))
    canvas.paste(projected,(390,0))
    canvas.paste(diff,(780,0))
    (out / 'images').mkdir(exist_ok=True)
    canvas.save(out / 'images' / f'{key}-{mode}.png', compress_level=2)
with (out / 'results.csv').open('w',newline='') as dest:
    writer=csv.writer(dest,lineterminator='\n')
    writer.writerow('key theme id reference_height actual_width actual_height projected_height compared_pixels changed_pixels unmatched_area changed_percent effects direct_pixels direct_changed direct_unmatched capture_source status'.split())
    writer.writerows(results)
different = {row[0] for row in results if row[-1] != "exact"}
pairs = len(results) // 2
print(f"Exact pairs {pairs - len(different)}/{pairs}, "
      f"exact images {sum(row[-1] == 'exact' for row in results)}/{len(results)}, "
      f"same dimensions {sum(row[-1] != 'different-size' for row in results)}/{len(results)}")
if args.require_exact and different:
    raise SystemExit(1)
