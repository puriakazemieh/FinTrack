"""Run on the FTDesign emulator from the Persian dashboard with a funded account.
Usage: python3 test_transaction_ui.py emulator-5574 /tmp/captures/light
Stops on review without submitting a transaction.
"""
import argparse
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()

    def adb(*command):
        return subprocess.check_output(["adb", "-s", args.serial, *command], timeout=45)

    if adb("emu", "avd", "name").splitlines()[0] != b"FTDesign":
        raise SystemExit("Requires the isolated FTDesign test emulator")
    args.output.mkdir(parents=True, exist_ok=True)

    def screen(stage, *expected):
        time.sleep(0.8)
        xml = "/data/local/tmp/fintrack-transaction.xml"
        adb("shell", "uiautomator", "dump", xml)
        tree = ET.fromstring(adb("exec-out", "cat", xml))
        adb("shell", "rm", "-f", xml)
        controls = {}
        for node in tree.iter("node"):
            if node.get("package") != "com.kazemieh.fintrack":
                continue
            name = node.get("text") or node.get("content-desc") or ""
            name = re.sub(r"[,٬\u200e\u200f]", "", name.strip())
            name = re.sub(r"\d", lambda m: str(int(m[0])), name)
            left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
            if name and left < right and top < bottom:
                controls[name] = f"input tap {(left + right)//2} {(top + bottom)//2}"
        (args.output / f"{stage}.png").write_bytes(adb("exec-out", "screencap", "-p"))
        for label in expected:
            if label not in controls:
                raise AssertionError(f"{stage} missing {label!r} in {list(controls)}")
        print(stage, "passed", flush=True)
        return controls

    def tap(controls, *labels):
        adb("shell", "; ".join(controls[label] for label in labels))

    review = "ادامه و بررسی"
    error = "مبلغ باید بیشتر از صفر باشد."
    tap(screen("dashboard", "خرج"), "خرج")
    tap(screen("keypad", review, "000", "9"), review)
    keys = screen("invalid", error, review)
    tap(keys, "1", "2", "5", "000")
    keys = screen("digits", "125000")
    if error in keys:
        raise AssertionError("Stale validation error")
    tap(keys, "حذف رقم")
    tap(screen("backspace", "12500"), "0")
    keys = screen("corrected", "125000", "2", "000")
    start = keys["000"].removeprefix("input tap ")
    end = keys["2"].removeprefix("input tap ")
    adb("shell", f"input swipe {start} {end} 500")
    tap(screen("scrolled", "125000", review), review)
    screen("review", "بررسی هزینه", "125000")


if __name__ == "__main__":
    main()
