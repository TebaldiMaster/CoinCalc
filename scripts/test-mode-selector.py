"""Exercise the compact payment selector on the installed release APK."""
import re
import subprocess
import time
from xml.etree import ElementTree

# The last four close the window that appears when a source does not answer.
DISMISS = {"OK", "Fechar", "Close", "Agora não", "Not now", "Got it", "Entendi",
           "Continue offline", "Quero continuar offline", "Use last data", "Usar último dado"}

def adb(*args):
    return subprocess.check_output(["adb", "shell", *args])

def tap(node):
    left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
    adb("input", "tap", str((left + right) // 2), str((top + bottom) // 2))

def labels(node):
    return {node.get("text", ""), *node.get("content-desc", "").split(", ")}

def wait_for(expected):
    for _ in range(20):
        adb("uiautomator", "dump", "/sdcard/coincalc-ui.xml")
        nodes = list(ElementTree.fromstring(adb("cat", "/sdcard/coincalc-ui.xml")).iter("node"))
        for node in nodes:
            if labels(node) & expected:
                return node
        for node in nodes:
            if labels(node) & DISMISS:
                tap(node)
                break
        time.sleep(1)
    visible = sorted(set.union(*(labels(n) for n in nodes)) - {""})
    raise AssertionError(f"Missing {expected}. Visible controls: {visible}")

adb("wm", "size", "1080x1920")
adb("wm", "density", "400")
adb("input", "keyevent", "KEYCODE_WAKEUP")
adb("wm", "dismiss-keyguard")
adb("am", "start", "-W", "-n", "com.tebaldi.coincalc/.MainActivity")
tap(wait_for({"Banco de dados e cartões", "Database and cards", "👛"}))
tap(wait_for({"Pagar", "Pay"}))
tap(wait_for({"OK"}))
wait_for({"Moeda de origem 1", "Source currency 1"})
tap(wait_for({"Banco de dados e cartões", "Database and cards", "👛"}))
tap(wait_for({"Câmbio", "Exchange"}))
tap(wait_for({"OK"}))
wait_for({"Moeda de destino 1", "Destination currency 1"})
