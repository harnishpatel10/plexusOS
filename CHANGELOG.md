# Changelog

All notable changes to PlexusOS are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Changed
- Wi-Fi is set up from `wpa_supplicant.conf` on the boot partition, like
  Raspberry Pi OS. The file is deleted from the boot partition once applied
  (`plexus-bootconfig`). Images no longer contain Wi-Fi credentials, so they
  can be published.
- `WIFI_SSID`, `WIFI_PSK`, `WIFI_COUNTRY`, `WIFI_ADDRESS`, `WIFI_GATEWAY` and
  `WIFI_DNS` are removed from `local.conf`.

- SSH is key-only (`dropbear -s -w`): password and root logins are refused.
  Root's password is locked; use the login user and `sudo`.
- Static `wlan0` address is now set with `PLEXUS_WIFI_ADDRESS`,
  `PLEXUS_WIFI_GATEWAY`, `PLEXUS_WIFI_DNS` (default DHCP).

### Removed
- BusyBox `syslogd`/`klogd`: journald already collects these logs.
- Dev-only image features `empty-root-password`, `allow-empty-password`,
  `allow-root-login`.

### Added
- Base system like Raspberry Pi OS Lite: GNU coreutils, grep, sed, gawk,
  findutils, diffutils, procps, psmisc, util-linux, iproute2, less, tar, gzip,
  xz, which, bash-completion replace BusyBox's versions.
- `curl`, `git`, `htop`, `tmux`, `rsync`, `file`, `usbutils`; `raspi-utils`
  (`vcgencmd`, `pinctrl`); `openssh-sftp-server` (scp/sftp/VS Code Remote).
- `tzdata`: `timedatectl set-timezone` works.
- All kernel modules (USB serial, exFAT, SPI, audio, `tun`, zram, ...).
- zram compressed swap.
- mDNS: the Pi answers to `plexus.local` (systemd-resolved).
- `/usr/sbin` and `/sbin` in every user's `PATH`.
- Hardware access without `sudo`, like Raspberry Pi OS: the login user is in
  `video`, `gpio`, `i2c`, `spi`, `dialout`, `audio`, `input`, with udev rules for
  `vcgencmd`, GPIO, I2C and SPI (`plexus-hwaccess`). Login shell is bash.
- Camera and hardware video codec drivers are not loaded (saves RAM); delete
  `/etc/modprobe.d/plexus-no-camera.conf` to use them.
- On-device C/C++ toolchain: `g++`/`gcc` 15.3, `binutils`, C/C++ headers,
  `make`; plus `nano`.
- `PLEXUS_USER_SSH_KEY`: public key(s) installed as the login user's
  `~/.ssh/authorized_keys`.
- Optional login user with `sudo` (`wheel` group), set in the git-ignored
  `build/conf/auto.conf` with `PLEXUS_USER`, `PLEXUS_USER_FULLNAME` and
  `PLEXUS_USER_PASSWORD_HASH` (a SHA-512 crypt hash, never the password).
- Root partition and filesystem grow to fill the SD card on first boot
  (`plexus-growfs`, one-shot systemd service).
- `meta-oe` layer from meta-openembedded: `btop`, `htop`, `nano`, `tmux` and
  thousands more packages for `apt install`.
- UTF-8 by default (`LANG=C.UTF-8`) for login shells and services, so
  tools like `btop` start without extra flags.
- `apt` / `dpkg` on the device. Packages are built as `.deb` and served from
  the build machine with `serve-packages.sh`.
- `VENDOR_NAME` in `/etc/os-release` and a login banner.
- `release.sh` to publish images to GitHub Releases with SHA-256 checksums.

### Fixed
- Wi-Fi never came up: the `brcmfmac` driver and `cfg80211` were built but not
  installed. The image now installs them plus `wireless-regdb`.

## [0.1.0] - 2026-11-30

### Added
- First bootable image for Raspberry Pi 4B (`raspberrypi4-64`) on Yocto 6.0
  "Wrynose" LTS: systemd, dropbear SSH, Wi-Fi auto-join, `.wic.xz` output.
