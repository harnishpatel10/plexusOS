#!/bin/sh
# Pick up Wi-Fi settings dropped on the boot partition (the FAT partition you
# see when the SD card is plugged into a computer), the same way Raspberry Pi
# OS does: /boot/wpa_supplicant.conf becomes the Wi-Fi config for wlan0.
#
# The file is deleted from the boot partition once applied, so the Wi-Fi
# password doesn't stay on the readable FAT partition. Runs on every boot in
# which the file is there (see the .service).
set -eu

BOOT=/boot
WPA_DEST=/etc/wpa_supplicant/wpa_supplicant-wlan0.conf

if [ -f "$BOOT/wpa_supplicant.conf" ]; then
    echo "plexus-bootconfig: installing Wi-Fi config from $BOOT/wpa_supplicant.conf"
    mkdir -p "$(dirname "$WPA_DEST")"
    # Strip Windows line endings (files edited on Windows/macOS editors) and
    # point the control socket at /run. Raspberry Pi OS templates use
    # "GROUP=netdev", a group PlexusOS doesn't have; wpa_supplicant refuses
    # to start with it.
    umask 077
    tr -d '\r' < "$BOOT/wpa_supplicant.conf" \
        | sed 's|^[[:space:]]*ctrl_interface=.*|ctrl_interface=/run/wpa_supplicant|' \
        > "$WPA_DEST.new"
    chmod 600 "$WPA_DEST.new"
    mv "$WPA_DEST.new" "$WPA_DEST"
    rm -f "$BOOT/wpa_supplicant.conf"
fi

sync
