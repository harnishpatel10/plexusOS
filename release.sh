#!/usr/bin/env bash
# Publish the current build to GitHub Releases as a DRAFT:
#   plexusos-<version>-rpi4-64.img.xz, .img.bmap, SHA256SUMS
# Usage: ./release.sh <version>      e.g. ./release.sh 0.1.0
#
# Refuses to publish an image that contains Wi-Fi credentials.
set -euo pipefail

VERSION="${1:?usage: ./release.sh <version>   (e.g. 0.1.0)}"
TOP="$(cd "$(dirname "$0")" && pwd)"
DEPLOY="$TOP/build/tmp/deploy/images/raspberrypi4-64"
IMG="$DEPLOY/plexus-image-raspberrypi4-64.rootfs.wic.xz"
BMAP="$DEPLOY/plexus-image-raspberrypi4-64.rootfs.wic.bmap"
OUT="$TOP/release/$VERSION"
NAME="plexusos-$VERSION-rpi4-64"

command -v gh >/dev/null || { echo "gh (GitHub CLI) is not installed" >&2; exit 1; }
command -v debugfs >/dev/null || { echo "debugfs (e2fsprogs) is not installed" >&2; exit 1; }
[ -e "$IMG" ] || { echo "No image at $IMG. Build first." >&2; exit 1; }

# --- Safety: never publish Wi-Fi credentials -------------------------------
WORK="$(mktemp -d)"; trap 'rm -rf "$WORK"' EXIT
xz -dc "$IMG" > "$WORK/img"
# Root filesystem = the Linux (type 83) partition.
read -r START SIZE < <(sfdisk -d "$WORK/img" | awk -F'[=,]' '/type=83/ {gsub(/ /,""); print $2, $4}')
dd if="$WORK/img" of="$WORK/rootfs" bs=512 skip="$START" count="$SIZE" status=none
if debugfs -R "cat /etc/wpa_supplicant/wpa_supplicant-wlan0.conf" "$WORK/rootfs" 2>/dev/null \
     | grep -qE '^[[:space:]]*psk="[^"]+"'; then
    echo "REFUSING: this image contains a Wi-Fi password." >&2
    echo "Release images must be built without WIFI_SSID / WIFI_PSK." >&2
    exit 1
fi
rm -f "$WORK/img" "$WORK/rootfs"

# --- Stage assets ------------------------------------------------------------
mkdir -p "$OUT"
cp -L "$IMG"  "$OUT/$NAME.img.xz"
cp -L "$BMAP" "$OUT/$NAME.img.bmap"
( cd "$OUT" && sha256sum "$NAME.img.xz" "$NAME.img.bmap" > SHA256SUMS )

NOTES="$OUT/NOTES.md"
cat > "$NOTES" <<EOF
## PlexusOS $VERSION for Raspberry Pi 4B (64-bit)

**Flash:** Raspberry Pi Imager → *Use custom* → \`$NAME.img.xz\`
(or \`bmaptool copy $NAME.img.xz /dev/sdX\`).

**Verify:** \`sha256sum -c SHA256SUMS --ignore-missing\`

\`\`\`
$(cat "$OUT/SHA256SUMS")
\`\`\`

See [CHANGELOG.md](../blob/main/CHANGELOG.md) for what changed.
EOF

# --- Publish as a draft (review it on GitHub, then press Publish) -------------
gh release create "v$VERSION" \
    "$OUT/$NAME.img.xz" "$OUT/$NAME.img.bmap" "$OUT/SHA256SUMS" \
    --title "PlexusOS $VERSION" --notes-file "$NOTES" --draft

echo "Draft release v$VERSION created. Review it on GitHub and publish."
