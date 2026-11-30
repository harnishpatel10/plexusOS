# Changelog

All notable changes to PlexusOS are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- Root partition and filesystem grow to fill the SD card on first boot
  (`plexus-growfs`, one-shot systemd service).
- `meta-oe` layer from meta-openembedded: `btop`, `htop`, `nano`, `tmux` and
  thousands more packages for `apt install`.
- UTF-8 by default (`LANG=C.UTF-8`) for login shells and services, so
  tools like `btop` start without extra flags.
- `apt` / `dpkg` on the device. Packages are built as `.deb` and served from
  the build machine with `serve-packages.sh`.
- Static IPv4 on `wlan0` (`WIFI_ADDRESS`, `WIFI_GATEWAY`, `WIFI_DNS`); set
  `WIFI_ADDRESS = ""` for DHCP.
- `VENDOR_NAME` in `/etc/os-release` and a login banner.
- `release.sh` to publish images to GitHub Releases with SHA-256 checksums.

### Fixed
- Wi-Fi never came up: the `brcmfmac` driver and `cfg80211` were built but not
  installed. The image now installs them plus `wireless-regdb`.

## [0.1.0] - 2026-11-30

### Added
- First bootable image for Raspberry Pi 4B (`raspberrypi4-64`) on Yocto 6.0
  "Wrynose" LTS: systemd, dropbear SSH, Wi-Fi auto-join, `.wic.xz` output.
