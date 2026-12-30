"""Measure RGB differences at 1 pixel per logical unit. Keep missing area separate."""
import csv
import json
import sys
from pathlib import Path
from PIL import Image, ImageChops

out = Path(__file__).resolve().parent
reference = Path(sys.argv[1])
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


with (out.parent / "pairs.csv").open() as source:
    jobs = list(csv.DictReader(source))
assert len(jobs) == 216 and len({(j['key'], j['theme']) for j in jobs}) == 216
results = []
for job in jobs:
    key, mode, frame = (job[k] for k in ("key", "theme", "frame"))
    expected = Image.open(reference / (frame + ".png")).convert("RGB")
    actual = Image.open(out.parents[1] / job["image"]).convert("RGB")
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
                    '+'.join(effects.get(frame, [])), direct, direct_changed, direct_outside, result])
    canvas = Image.new("RGB",(1170,max(projected.height,expected.height)), "#bbb")
    canvas.paste(expected,(0,0))
    canvas.paste(projected,(390,0))
    canvas.paste(diff,(780,0))
    (out / 'images').mkdir(exist_ok=True)
    canvas.save(out / 'images' / f'{key}-{mode}.png', compress_level=2)
with (out / 'results.csv').open('w',newline='') as dest:
    writer=csv.writer(dest,lineterminator='\n')
    writer.writerow('key theme id reference_height actual_width actual_height projected_height compared_pixels changed_pixels unmatched_area changed_percent effects direct_pixels direct_changed direct_unmatched status'.split())
    writer.writerows(results)
print('Pairs',len(results)//2,'exact',sum(row[-1]=='exact' for row in results),
      'same dimensions',sum(row[-1]!='different-size' for row in results))
