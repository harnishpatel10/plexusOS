#!/usr/bin/env bash
# Serve this build's .deb packages so the Pi can `apt update && apt install <pkg>`.
# Usage: ./serve-packages.sh [package ...]
#   With package names, builds them first (e.g. ./serve-packages.sh htop nano).
# Stop with Ctrl-C. The Pi expects this at http://<vm-ip>:8000 (PACKAGE_FEED_URIS).
set -euo pipefail

TOP="$(cd "$(dirname "$0")" && pwd)"
cd "$TOP"
set +u
source layers/openembedded-core/oe-init-build-env build >/dev/null
set -u

if [ "$#" -gt 0 ]; then
    bitbake "$@"
fi
bitbake package-index        # regenerate the Packages index apt reads

cd "$TOP/build/tmp/deploy/deb"
echo "Serving $(pwd) on port 8000. On the Pi: apt update && apt install <pkg>"
exec python3 -m http.server 8000
