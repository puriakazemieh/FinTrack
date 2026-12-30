"""Exercise the acceptance gate with synthetic images in an isolated directory."""
import csv
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from PIL import Image


class PixelGateTest(unittest.TestCase):
    def test_strict_comparison(self):
        source = Path(__file__).resolve().parents[2]
        with tempfile.TemporaryDirectory() as work:
            root = Path(work)
            pixels = root / "evidence/pixels"
            pixels.mkdir(parents=True)
            shutil.copy(source / "screens.csv", root)
            shutil.copy(source / "evidence/pixels/compare.py", pixels)
            with (source / "evidence/pairs.csv").open() as manifest:
                rows = list(csv.DictReader(manifest))

            def check(expected_exit):
                with (root / "evidence/pairs.csv").open("w", newline="") as output:
                    writer = csv.DictWriter(output, fieldnames=rows[0].keys())
                    writer.writeheader()
                    writer.writerows(rows)
                run = subprocess.run(
                    [sys.executable, pixels / "compare.py", root, "--require-exact"],
                    capture_output=True, text=True,
                )
                self.assertEqual(run.returncode, expected_exit, run.stdout + run.stderr)
                if expected_exit != 2:
                    with (pixels / "results.csv").open() as results:
                        return list(csv.DictReader(results))[-1]

            for index, row in enumerate(rows):
                row["image"] = f"actual-{index}.png"
                image = Image.new("RGB", (390, 4), (index, 31, 53))
                image.save(root / row["image"])
                image.save(root / (row["frame"] + ".png"))

            self.assertEqual(check(0)["status"], "exact")
            last = root / rows[-1]["image"]
            image.putpixel((0, 0), (len(rows) - 1, 32, 53))
            image.save(last)
            self.assertEqual(check(1)["direct_changed"], "1")
            image.crop((0, 1, 390, 4)).save(last)
            self.assertEqual(check(1)["direct_unmatched"], "390")
            rows[0]["frame"], rows[1]["frame"] = rows[1]["frame"], rows[0]["frame"]
            check(2)


if __name__ == "__main__":
    unittest.main()
