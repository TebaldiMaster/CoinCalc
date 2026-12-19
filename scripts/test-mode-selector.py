"""Exercise the compact payment selector in the Android emulator."""
import re
import subprocess
import time
from xml.etree import ElementTree

def tap_label(labels):
    for attempt in range(10):
        subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/coincalc-ui.xml"], check=True)
        tree = ElementTree.fromstring(subprocess.check_output(["adb", "shell", "cat", "/sdcard/coincalc-ui.xml"]))
        for node in tree.iter("node"):
            if any(node.get(key) in labels for key in ("text", "content-desc")):
                left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
                subprocess.run(["adb", "shell", "input", "tap", str((left+right)//2), str((top+bottom)//2)], check=True)
                return
        time.sleep(1)
    raise AssertionError(labels)

tap_label({"Banco de dados e cartões", "Database and cards", "👛"})
tap_label({"Pagar","Pay"})
tap_label({"Câmbio","Exchange"})
