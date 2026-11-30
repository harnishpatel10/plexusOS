SUMMARY = "PlexusOS minimal image for Raspberry Pi 4B"
LICENSE = "MIT"

inherit core-image

# Smallest bootable system + SSH so you can log in over Ethernet.
IMAGE_INSTALL = "packagegroup-core-boot ${CORE_IMAGE_EXTRA_INSTALL}"
IMAGE_FEATURES += "ssh-server-dropbear"

# apt + dpkg on the device (packages come from PACKAGE_FEED_URIS, see distro conf).
IMAGE_FEATURES += "package-management"

# Wi-Fi: Pi 4B radio firmware + auto-join (credentials come from local.conf).
IMAGE_INSTALL += "linux-firmware-rpidistro-bcm43455 plexus-wifi"

# Wi-Fi driver. packagegroup-core-boot installs no kernel modules, so without
# these wlan0 never appears. brcmfmac pulls in brcmutil + cfg80211; -cyw is the
# vendor module for the Pi's Cypress chip. regdb lets WIFI_COUNTRY take effect.
IMAGE_INSTALL += "kernel-module-brcmfmac kernel-module-brcmfmac-cyw wireless-regdb-static"

# First boot: grow the root partition + filesystem to fill the SD card.
IMAGE_INSTALL += "plexus-growfs"

# DEV ONLY: root login with no password (serial + SSH). Remove before flying.
IMAGE_FEATURES += "empty-root-password allow-empty-password allow-root-login"

# One compressed SD-card image (Pi Imager reads .xz) + bmap for bmaptool.
IMAGE_FSTYPES = "wic.xz wic.bmap"
