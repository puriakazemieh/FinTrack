"""Check the Persian savings screens on FTDesign, without saving a goal or changing preferences.

Start from the dashboard with the Goals tool enabled and at least one saved goal.
Run python3 test_savings_ui.py emulator-5574 /tmp/savings/light for each theme.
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
    parser.add_argument("--goal", default="سفر", help="Name of a saved goal in the test fixture")
    args = parser.parse_args()

    def adb(*command):
        return subprocess.check_output(["adb", "-s", args.serial, *command], timeout=45)

    if adb("emu", "avd", "name").splitlines()[0] != b"FTDesign":
        raise SystemExit("Requires the isolated FTDesign test emulator")
    args.output.mkdir(parents=True, exist_ok=True)

    def capture(stage, *labels):
        time.sleep(1)
        remote = "/data/local/tmp/ft-savings.xml"
        adb("shell", "uiautomator", "dump", remote)
        root = ET.fromstring(adb("exec-out", "cat", remote))
        adb("shell", "rm", "-f", remote)
        controls = {}
        for node in root.iter("node"):
            if node.get("package") != "com.kazemieh.fintrack":
                continue
            label = node.get("text") or node.get("content-desc")
            if node.get("class") == "android.widget.EditText":
                label = "input"
            left, top, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds")))
            if label and left < right and top < bottom:
                controls.setdefault(label, ((left + right) // 2, (top + bottom) // 2))
        (args.output / f"{stage}.png").write_bytes(adb("exec-out", "screencap", "-p"))
        missing = set(labels).difference(controls)
        if missing:
            raise AssertionError(f"{stage} missing {missing}")
        print(stage, "passed", flush=True)
        return controls

    def tap(controls, label):
        x, y = controls[label]
        adb("shell", "input", "tap", str(x), str(y))

    tap(capture("dashboard", "ابزارها"), "ابزارها")
    tap(capture("tools", "هدف‌ها"), "هدف‌ها")
    add = "افزایش پس‌انداز"
    goals = capture("goals", "هدف‌های مالی", "افزودن هدف", "جستجو", args.goal)
    tap(goals, args.goal)
    tap(capture("detail", add, "ویرایش"), add)
    capture("contribution", "افزایش پس‌انداز", "input")
    adb("shell", "input", "keyevent", "4")
    tap(capture("returned", "جستجو"), "جستجو")
    tap(capture("search", "input"), "input")
    adb("shell", "input", "text", "ftnomatch49128")
    adb("shell", "input", "keyevent", "4")
    empty = capture("empty", "جست‌وجوی بدون نتیجه", "پاک کردن")
    if args.goal in empty:
        raise AssertionError("Hidden goal still actionable after filtering")
    tap(empty, "پاک کردن")
    tap(capture("cleared", args.goal, "سبدها"), "سبدها")
    tap(capture("baskets", "سبدهای پس‌انداز", "ایجاد سبد"), "ایجاد سبد")
    capture("create", "عنوان", "ذخیره")
    adb("shell", "input", "keyevent", "4")
    tap(capture("cancelled", "آزادی مالی", "ایجاد سبد"), "آزادی مالی")
    tap(capture("coverage", "پوشش هزینه با صندوق اضطراری", "نقشه راه"), "نقشه راه")
    capture("stages", "نقشه راه", "وابستگی مالی")
    adb("shell", "input", "keyevent", "4")
    capture("closed", "پوشش هزینه با صندوق اضطراری")


if __name__ == "__main__":
    main()
