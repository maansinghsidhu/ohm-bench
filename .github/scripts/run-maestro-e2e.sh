#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.ohmbench"
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n
export PATH="$HOME/.maestro/bin:$PATH"

if ! command -v maestro >/dev/null 2>&1; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
  export PATH="$HOME/.maestro/bin:$PATH"
fi
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

dismiss_system_anr() {
  adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
  for _attempt in 1 2 3; do
    adb shell rm -f /sdcard/anr_check.xml >/dev/null 2>&1 || true
    if ! adb shell uiautomator dump /sdcard/anr_check.xml >/dev/null 2>&1; then
      sleep 1
      continue
    fi
    WAIT_COORDS=$(adb exec-out cat /sdcard/anr_check.xml 2>/dev/null | python3 -c '
import sys, re, xml.etree.ElementTree as ET
raw = sys.stdin.read()
start = raw.find("<hierarchy")
if start == -1:
    sys.exit(0)
root = ET.fromstring(raw[start:])
texts = [n.attrib.get("text", "") for n in root.iter("node")]
if not any("isn\x27t responding" in t for t in texts):
    sys.exit(0)
for n in root.iter("node"):
    if n.attrib.get("resource-id") == "android:id/aerr_wait" or n.attrib.get("text") == "Wait":
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.attrib.get("bounds", ""))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
            break
' || true)
    if [ -n "$WAIT_COORDS" ]; then
      echo "Dismissing System ANR dialog via Wait ($WAIT_COORDS)..."
      adb shell input tap $WAIT_COORDS
      sleep 2
    else
      break
    fi
  done
}

adb shell settings put secure anr_show_background 0 >/dev/null 2>&1 || true
dismiss_system_anr

# Clear logcat buffer before E2E run for strict 0-crash assertion
adb logcat -c

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "::error::No .maestro/*.yaml flows found!"
  MAESTRO_EXIT=1
fi

# Collect all button screenshots written by Maestro into maestro-artifacts/buttons (stripping btn_ prefix)
while IFS= read -r -d '' png; do
  base=$(basename "$png")
  clean="${base#btn_}"
  mv "$png" "maestro-artifacts/buttons/$clean"
done < <(find . "$HOME/.maestro" -name "btn_*.png" -print0 2>/dev/null || true)
find . -maxdepth 1 -name "*.png" -exec mv {} maestro-artifacts/buttons/ \; 2>/dev/null || true
adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# 13-Language Real Emulator Screenshot Sweep
echo "Starting 13-language real emulator screenshot sweep..."
for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  adb shell am start -W -n "$APP_ID/.MainActivity" >/dev/null
  sleep 2
  dismiss_system_anr
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  # Locate top_bar_settings_button via UIAutomator XML (works in both LTR and RTL)
  adb shell rm -f /sdcard/ui.xml
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || {
    sleep 1
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  }
  COORDS=$(adb exec-out cat /sdcard/ui.xml 2>/dev/null | python3 -c '
import sys, re, xml.etree.ElementTree as ET
raw = sys.stdin.read()
start = raw.find("<hierarchy")
if start == -1:
    sys.exit(0)
root = ET.fromstring(raw[start:])
for node in root.iter("node"):
    if node.attrib.get("resource-id") == "top_bar_settings_button":
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
            break
' || true)
  if [ -n "$COORDS" ]; then
    adb shell input tap $COORDS
    sleep 2
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  else
    echo "::warning::Could not locate top_bar_settings_button for locale $LOCALE"
  fi
done

# Reset app locale
adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Generate contact sheets while keeping all individual full-res PNGs
python3 -m venv /tmp/pil-venv
/tmp/pil-venv/bin/pip install --quiet pillow
/tmp/pil-venv/bin/python - <<'PY'
import glob
import math
import os
from PIL import Image, ImageDraw

def make_contact_sheet(pattern: str, out_path: str, cols: int = 4) -> None:
    paths = sorted(glob.glob(pattern))
    if not paths:
        print(f"No images matched {pattern}")
        return
    tile_w, tile_h = 360, 780
    header_h = 28
    rows = math.ceil(len(paths) / cols)
    sheet = Image.new("RGB", (cols * tile_w, rows * (tile_h + header_h)), (16, 24, 20))
    draw = ImageDraw.Draw(sheet)
    for idx, p in enumerate(paths):
        r, c = divmod(idx, cols)
        x0, y0 = c * tile_w, r * (tile_h + header_h)
        label = os.path.basename(p)
        draw.text((x0 + 8, y0 + 6), label, fill=(245, 158, 11))
        with Image.open(p) as im:
            im_resized = im.convert("RGB").resize((tile_w, tile_h), Image.Resampling.LANCZOS)
            sheet.paste(im_resized, (x0, y0 + header_h))
    sheet.save(out_path)
    print(f"Saved contact sheet: {out_path} ({len(paths)} images)")

make_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=5)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=4)
PY

# Capture full logcat and assert zero fatal crashes across Maestro + 13-locale sweep
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt || true)
if [ -n "$CRASH_HITS" ]; then
  if grep -B 2 -A 10 -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt | grep -q "$APP_ID"; then
    echo "::error::Logcat 0-crash assertion FAILED for $APP_ID!"
    grep -A 25 -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt | head -n 80
    exit 1
  fi
fi
echo "PASS: Logcat 0-crash assertion verified for $APP_ID across Maestro E2E & 13 locales."

exit $MAESTRO_EXIT
