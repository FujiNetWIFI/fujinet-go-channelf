#!/usr/bin/env bash
# Build the signed release: the APK for GitHub and the bundle for Google Play.
set -euo pipefail
cd "$(dirname "$0")/.."
roms="${CHF_ROMS:?set CHF_ROMS to a directory with the BIOS and cartridges, to look for in the packages}"
[[ -f keystore.properties ]] || { echo "keystore.properties missing (see docs/play-checklist.md)" >&2; exit 1; }
tools/build.sh :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease
apk=app/build/outputs/apk/release/app-release.apk
aab=app/build/outputs/bundle/release/app-release.aab
config="$(mktemp)"; trap 'rm -f "$config"' EXIT      # FujiNet's own, and built in
python3 -c 'import re, sys; sys.stdout.buffer.write(bytes(int(b, 16) for b in re.findall(r"0x([0-9a-fA-F]{2})\b", sys.stdin.read())))' \
    < app/src/main/cpp-generated/channelf/core/chf/fuji-generated/fujiconfigrom.h > "$config"
for f in "$apk" "$aab"; do
    [[ -f "$f" ]] || { echo "not built: $f" >&2; exit 1; }
    # Kotlin's own file and FujiNet's MSX boot sector are no ROMs
    if unzip -Z1 "$f" | grep -vE '(^|/)DebugProbesKt\.bin$|(^|/)fujinet/data/msx/bootsect\.bin$' | grep -iE '\.(rom|bin|chf)$|keystore'; then
        echo "should not ship in $f" >&2; exit 1
    fi
    python3 tools/no_embedded_roms.py "$f" "$roms" "$config"
done
keytool -printcert -jarfile "$aab" | head -5
echo "GitHub: $apk"
echo "Play:   $aab"
