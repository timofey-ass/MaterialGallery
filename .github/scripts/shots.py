"""Install the debug APK on the CI emulator, walk the main screens, save screenshots to out/."""
import glob, os, re, subprocess, time, xml.etree.ElementTree as ET

PKG = "app.materialgallery.debug"
os.makedirs("out", exist_ok=True)

def adb(*args, check=False):
    return subprocess.run(["adb", *args], capture_output=True, check=check).stdout

def shot(name):
    time.sleep(3)
    with open(f"out/{name}.png", "wb") as f:
        f.write(adb("exec-out", "screencap", "-p"))

def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    try:
        return list(ET.fromstring(adb("shell", "cat", "/sdcard/ui.xml")).iter("node"))
    except ET.ParseError:
        return []

def tap(*labels):
    for n in nodes():
        if n.get("text") in labels or n.get("content-desc") in labels:
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            time.sleep(2)
            return True
    return False

# 40 coloured pictures spread over three years
import struct, zlib, colorsys
def png(path, hue):
    w = h = 600
    rows = b""
    for y in range(h):
        r, g, b = colorsys.hsv_to_rgb(hue, 0.55, 0.45 + 0.5 * y / h)
        rows += b"\0" + bytes((int(r * 255), int(g * 255), int(b * 255))) * w
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0))
                           + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b""))

apk = glob.glob("app/build/outputs/apk/debug/*.apk")[0]
adb("install", "-g", apk, check=True)
adb("shell", "appops", "set", PKG, "MANAGE_EXTERNAL_STORAGE", "allow")
adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "ru-RU")
adb("shell", "mkdir", "-p", "/sdcard/DCIM/Camera", "/sdcard/Pictures/Screenshots")
for i in range(40):
    png("p.png", i / 40)
    folder = "DCIM/Camera" if i % 4 else "Pictures/Screenshots"
    path = f"/sdcard/{folder}/img{i:02d}.png"
    adb("push", "p.png", path)
    adb("shell", "touch", "-d", f"{2024 + i // 14}-{1 + i % 12:02d}-15T12:00:00", path)
    adb("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", f"file://{path}")
time.sleep(10)

adb("shell", "am", "start", "-W", "-n", f"{PKG}/com.inferno.gallery.MainActivity")
time.sleep(8)
shot("00-start")
# walk through the setup wizard
for step in range(20):
    if tap("Photos", "Фото") and not tap("Next", "Далее"):
        break
    if not tap("Get Started", "Начать", "Next", "Далее", "Skip", "Пропустить", "Finish", "Done", "Allow",
               "Start Exploring", "Enter Gallery", "Complete Setup"):
        shot(f"wizard-{step:02d}")
time.sleep(5)
shot("01-photos")
adb("shell", "input", "swipe", "500", "800", "500", "1700", "300"); shot("02-scrolled")
if tap("Years", "Годы"): shot("03-years")
if tap("Months", "Месяцы"): shot("04-months")
tap("All", "Все")
if tap("Collections", "Коллекции"): shot("05-collections")
if tap("Photos", "Фото"):
    adb("shell", "input", "tap", "200", "1700"); shot("06-viewer")
    adb("shell", "input", "keyevent", "BACK")
open("out/ui.txt", "w").write("\n".join(n.get("text") or n.get("content-desc") or "" for n in nodes()))
open("out/logcat.txt", "wb").write(adb("logcat", "-d", "-t", "400", "AndroidRuntime:E", "*:S"))
