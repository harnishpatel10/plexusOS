#!/usr/bin/env bash
# One-time setup for PlexusOS: fetch Yocto Wrynose layers, write build config.
# Run from the folder that contains this script and meta-plexus/.
set -euo pipefail

TOP="$(cd "$(dirname "$0")" && pwd)"
YOCTO_TAG="yocto-6.0.4"   # Wrynose LTS point release
RPI_BRANCH="wrynose"
OE_BRANCH="wrynose"      # meta-openembedded (btop, htop, nano, tmux, ...)

mkdir -p "$TOP/layers"
cd "$TOP/layers"

clone() {  # clone <url> <branch-or-tag> <dir>
    if [ ! -d "$3" ]; then
        git clone -b "$2" "$1" "$3"
    fi
}

clone https://git.openembedded.org/bitbake           "$YOCTO_TAG"  bitbake
clone https://git.openembedded.org/openembedded-core "$YOCTO_TAG"  openembedded-core
clone https://git.yoctoproject.org/meta-yocto        "$YOCTO_TAG"  meta-yocto
clone https://github.com/agherzan/meta-raspberrypi   "$RPI_BRANCH" meta-raspberrypi
clone https://github.com/openembedded/meta-openembedded "$OE_BRANCH" meta-openembedded

mkdir -p "$TOP/build/conf"

# Only write config once, so your later edits are kept.
if [ ! -f "$TOP/build/conf/local.conf" ]; then
cat > "$TOP/build/conf/local.conf" <<'EOF'
MACHINE = "raspberrypi4-64"
DISTRO = "plexusos"

# Keep downloads and sstate outside build/ so you can wipe build/ freely.
DL_DIR = "${TOPDIR}/../downloads"
SSTATE_DIR = "${TOPDIR}/../sstate-cache"

# Sized for a VM with ~8-12 GB RAM. Raise both if the VM has more.
BB_NUMBER_THREADS = "4"
PARALLEL_MAKE = "-j 4"

# Delete each recipe's work dir after it builds: saves tens of GB.
INHERIT += "rm_work"

# Serial console on GPIO14/15 (pins 8/10) for debugging boot.
ENABLE_UART = "1"

# Wi-Fi the Pi joins on boot (WPA2). Fill these in before building.
# Don't use a double quote (") in either value.
WIFI_SSID = ""
WIFI_PSK = ""
WIFI_COUNTRY = "US"

CONF_VERSION = "2"
EOF
fi

if [ ! -f "$TOP/build/conf/bblayers.conf" ]; then
cat > "$TOP/build/conf/bblayers.conf" <<EOF
LCONF_VERSION = "7"
BBPATH = "\${TOPDIR}"
BBFILES ?= ""

BBLAYERS ?= " \\
  $TOP/layers/openembedded-core/meta \\
  $TOP/layers/meta-yocto/meta-poky \\
  $TOP/layers/meta-raspberrypi \\
  $TOP/layers/meta-openembedded/meta-oe \\
  $TOP/meta-plexus \\
"
EOF
fi

echo
echo "Setup done. First set WIFI_SSID and WIFI_PSK in build/conf/local.conf."
echo "Then build:"
echo "  cd $TOP"
echo "  source layers/openembedded-core/oe-init-build-env build"
echo "  bitbake plexus-image"
