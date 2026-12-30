"""Run on the FTDesign emulator from the Persian dashboard with a funded account and a visible recent expense.
Usage: python3 test_transaction_ui.py emulator-5574 /tmp/captures/light
Checks the shared create/edit sheet without submitting a transaction.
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

    save = "ذخیره تراکنش"
    error = "مبلغ باید بیشتر از صفر باشد."
    fields = ("هزینه", "درآمد", "انتقال", "ورود مبلغ", "ماشین‌حساب", "دسته", "منبع", "زمان", "جزئیات و پیوست‌ها")
    home = screen("dashboard", "خرج", "نمایش نمودار موجودی", "منبع جدید")
    tap(home, "نمایش نمودار موجودی")
    tap(screen("chart", "پنهان کردن نمودار موجودی"), "پنهان کردن نمودار موجودی")
    home = screen("collapsed", "نمایش نمودار موجودی")
    recent = next(name for name in home if re.fullmatch(r"-\d+(?: تومان)?", name))
    tap(home, recent)
    edit = screen("edit", "ویرایش تراکنش", "ذخیره تغییرات", "حذف", *fields)
    if "تمام" in edit:
        raise AssertionError("Amount keypad should not cover the editor")
    adb("shell", "input keyevent 4")
    tap(screen("returned", "خرج"), "خرج")
    tap(screen("auto-keypad", "تمام", "000", "حذف رقم"), "تمام")
    create = screen("create", "تراکنش جدید", save, *fields)
    if "حذف" in create:
        raise AssertionError("Delete exposed on a new transaction")
    tap(create, save)
    tap(screen("invalid", error, save), "ورود مبلغ")
    pad = screen("keypad", "تمام", "000", "حذف رقم")
    tap(pad, "1", "2", "5", "000")
    tap(screen("keyed", "تمام"), "تمام")
    keys = screen("digits", "125000", save)
    if error in keys:
        raise AssertionError("Stale validation error")
    if "افراد مرتبط" in create:
        raise AssertionError("Details expanded on entry")
    tap(keys, "جزئیات و پیوست‌ها")
    details = screen("details", "ساعت", "افراد مرتبط", "برچسب‌ها", save)
    tap(details, "جزئیات و پیوست‌ها")
    adb("shell", "input swipe 390 500 390 1380 550")
    tap(screen("closed", "درآمد"), "درآمد")
    tap(screen("income", "درآمد", save), "انتقال")
    screen("transfer", "کارمزد", "انتقال", save)


if __name__ == "__main__":
    main()
