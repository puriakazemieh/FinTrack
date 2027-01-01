"""Map the desktop Pen 1× PNG archive to the frame IDs used by compare.py."""
import argparse
import csv
import json
from pathlib import Path
from zipfile import ZipFile

design = Path(__file__).resolve().parents[2]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("archive", type=Path)
parser.add_argument("output", type=Path)
args = parser.parse_args()

document = json.loads((design / "FinTrack.pen").read_text())
page = next(node for node in document["children"] if node["id"] == "OUQwc")
names_by_id = {node["id"]: node["name"] for node in page["children"]}
with (design / "screens.csv").open(encoding="utf-8-sig") as source:
    ids = [row[f"{mode}_id"] for row in csv.DictReader(source) for mode in ("light", "dark")]

with ZipFile(args.archive) as archive:
    files = {}
    for entry in archive.infolist():
        name = entry.filename
        if not entry.flag_bits & 0x800:
            # Pen writes UTF-8 names even when the ZIP encoding flag is unset.
            try:
                name = name.encode("cp437").decode("utf-8")
            except (UnicodeEncodeError, UnicodeDecodeError):
                pass
        if name.endswith(".png"):
            files.setdefault(name, []).append(entry)

    matches = {}
    for frame_id in ids:
        filename = f"{names_by_id[frame_id]}.png"
        entries = files.get(filename, []) or files.get(filename.replace("\u200c", "!"), [])
        if len(entries) != 1:
            parser.error(f"Expected one PNG for {frame_id} ({filename!r}), found {len(entries)}")
        matches[frame_id] = entries[0]

    args.output.mkdir(parents=True, exist_ok=True)
    for frame_id, entry in matches.items():
        (args.output / f"{frame_id}.png").write_bytes(archive.read(entry))

print(f"Mapped {len(matches)} Pen frames")
