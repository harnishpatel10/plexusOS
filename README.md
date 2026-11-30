<div align="center">

# PlexusOS

**A minimal, reproducible Linux distribution for the Raspberry Pi 4, built with Yocto.**

[![Yocto](https://img.shields.io/badge/Yocto-6.0%20Wrynose%20LTS-0a72b8)](https://www.yoctoproject.org/)
[![Board](https://img.shields.io/badge/board-Raspberry%20Pi%204B-c51a4a)](https://www.raspberrypi.com/products/raspberry-pi-4-model-b/)
[![Arch](https://img.shields.io/badge/arch-aarch64-555)](#)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)

[Download](#download) · [Quick start](#quick-start) · [Build from source](#build-from-source) · [Configuration](#configuration) · [Packages](#installing-packages)

</div>

---

PlexusOS boots a Raspberry Pi 4 into a small, headless systemd system that
joins your Wi-Fi and accepts SSH within about 30 seconds. It is built from
source with the Yocto Project, so every byte on the SD card is accounted for
and the whole OS is described by one small layer, `meta-plexus`.

| | |
|---|---|
| **Base** | Yocto Project 6.0 "Wrynose" LTS (`yocto-6.0.4`) + `meta-raspberrypi` + `meta-oe` |
| **Kernel** | Linux 6.18 (Raspberry Pi fork), 64-bit |
| **Init** | systemd, systemd-networkd |
| **Networking** | Wi-Fi (WPA2/WPA3-transition) with static IP or DHCP; Ethernet via DHCP |
| **Remote access** | SSH (dropbear) |
| **Packages** | `.deb`, with `apt` and `dpkg` on the device |
| **Image size** | ~46 MB compressed; the root filesystem grows to fill the SD card on first boot |

## Download

Prebuilt images are published on the
[**Releases**](../../releases) page. Each release has:

| File | Use |
|---|---|
| `plexusos-<version>-rpi4-64.img.xz` | The SD-card image. Flash this. |
| `plexusos-<version>-rpi4-64.img.bmap` | Block map for fast flashing with `bmaptool` (optional). |
| `SHA256SUMS` | Checksums. Verify before flashing. |

```bash
sha256sum -c SHA256SUMS --ignore-missing
```

> [!IMPORTANT]
> Wi-Fi credentials are compiled into the image at build time, so release
> images can't include them. To use Wi-Fi, [build your own
> image](#build-from-source) with your network set in `local.conf`.

## Quick start

1. **Flash.** Open [Raspberry Pi Imager](https://www.raspberrypi.com/software/),
   choose **Choose OS → Use custom**, and pick the `.img.xz` file.
   Skip Imager's *OS customisation*: it only applies to Raspberry Pi OS.
2. **Boot.** Insert the card and power on. The Pi is ready in about 30 s.
3. **Connect.**
   ```bash
   ssh root@<pi-ip>          # no password on development builds
   ```
   You'll see:
   ```
     PlexusOS 0.1 (genesis)
     Built by Harnish Patel
   ```
4. **Check it.**
   ```bash
   cat /etc/os-release                      # NAME="PlexusOS"
   networkctl                               # wlan0: routable
   systemctl status wpa_supplicant@wlan0    # active (running)
   ```

Tip: add an alias to `~/.ssh/config` on your computer so `ssh plexus` works:

```
Host plexus
    HostName <pi-ip>
    User root
```

## Build from source

### Requirements

| | Minimum |
|---|---|
| Host | Ubuntu 24.04 or later (x86-64), native or VM |
| Disk | 100 GB free, on a case-sensitive filesystem |
| RAM | 8 GB + 8 GB swap (16 GB+ recommended) |
| Time | 1–4 h for the first build; minutes afterwards |

> [!WARNING]
> Don't build on a macOS shared folder (for example a VM's `/media/share`).
> macOS filesystems are case-insensitive and Yocto builds break on them.

### 1. Install host packages

```bash
sudo apt-get install build-essential chrpath cpio debianutils diffstat file \
  gawk gcc git iputils-ping libacl1 libcrypt-dev locales python3 python3-git \
  python3-jinja2 python3-pexpect python3-pip python3-subunit socat texinfo \
  unzip wget xz-utils zstd
sudo locale-gen en_US.UTF-8
```

On Ubuntu 24.04 and later, allow bitbake to use user namespaces:

```bash
sudo tee /etc/apparmor.d/bitbake >/dev/null <<'EOF'
abi <abi/4.0>,
include <tunables/global>
profile bitbake /**/bitbake/bin/bitbake flags=(unconfined) {
  userns,
}
EOF
sudo apparmor_parser -r /etc/apparmor.d/bitbake
```

### 2. Fetch layers and create the build config

```bash
git clone https://github.com/harnishpatel10/plexusos.git && cd plexusos
./setup.sh
```

`setup.sh` clones the pinned upstream layers into `layers/` and writes
`build/conf/local.conf` and `build/conf/bblayers.conf`. It runs once; later
runs keep your edits.

### 3. Set your Wi-Fi

Edit `build/conf/local.conf`:

```
WIFI_SSID = "YourNetworkName"
WIFI_PSK = "YourPassword"
WIFI_COUNTRY = "US"
```

Keep the double quotes around each value. The values themselves can't contain
a `"`, and the password must be 8–63 characters. `build/` is git-ignored, so
the password never reaches the repository.

### 4. Build

```bash
source layers/openembedded-core/oe-init-build-env build
bitbake plexus-image
```

The image is written to
`build/tmp/deploy/images/raspberrypi4-64/plexus-image-raspberrypi4-64.rootfs.wic.xz`.
Copy it with `cp -L`: the file is a symlink.

## Configuration

Set these in `build/conf/local.conf` and re-run `bitbake plexus-image`. Only the
affected recipes rebuild.

| Variable | Default | Meaning |
|---|---|---|
| `WIFI_SSID` | *(required)* | Network name |
| `WIFI_PSK` | *(required)* | Password, 8–63 characters |
| `WIFI_COUNTRY` | `US` | Regulatory domain (ISO 3166 code) |
| `WIFI_ADDRESS` | `192.168.0.157/24` | Static IPv4 for `wlan0`. Set to `""` for DHCP. |
| `WIFI_GATEWAY` | `192.168.0.1` | Default gateway (static mode) |
| `WIFI_DNS` | `192.168.0.1 1.1.1.1` | DNS servers, space-separated (static mode) |
| `PACKAGE_FEED_URIS` | `http://192.168.0.178:8000` | `apt` repository the device uses (your build machine) |
| `BB_NUMBER_THREADS` / `PARALLEL_MAKE` | `4` / `-j 4` | Build parallelism. Raise these on hosts with more RAM. |

The network defaults match the author's LAN. Override them for yours.

## Installing packages

PlexusOS ships `apt` and `dpkg`. Packages come from **your own build**, served
from the build machine:

```bash
# On the build machine: build what you need, then serve the repository
./serve-packages.sh htop nano

# On the Pi
apt update
apt install htop nano
dpkg -i some-package_1.0_arm64.deb   # a single .deb also works
```

Any recipe in the configured layers can be installed this way: OpenEmbedded-Core
plus `meta-oe` (for example `btop`, `htop`, `nano`, `tmux`, `vim`, `curl`,
`python3`). Search with `bitbake-layers show-recipes '*name*'`. Built `.deb`
files are in `build/tmp/deploy/deb/`.

> [!NOTE]
> Packages from Debian or Raspberry Pi OS repositories are not compatible.
> They are built against a different base system.

To make a package part of every image instead, add it to `IMAGE_INSTALL` in
`meta-plexus/recipes-core/images/plexus-image.bb`.

## Repository layout

```
plexusos/
├── setup.sh                  # fetch pinned layers, write build/conf (run once)
├── serve-packages.sh         # build + serve .deb packages to devices
├── release.sh                # publish an image to GitHub Releases
└── meta-plexus/              # the PlexusOS layer
    ├── conf/
    │   ├── layer.conf
    │   └── distro/plexusos.conf               # distro policy: systemd, .deb, feed
    ├── recipes-core/
    │   ├── images/plexus-image.bb             # what goes into the image
    │   ├── base-files/base-files_%.bbappend   # login banner
    │   ├── plexus-growfs/                     # first boot: grow root to fill the card
    │   └── os-release/os-release.bbappend     # /etc/os-release fields
    └── recipes-connectivity/
        └── plexus-wifi/plexus-wifi.bb         # Wi-Fi auto-join + IP config
```

## Troubleshooting

| Symptom | Check |
|---|---|
| Pi not on the network | Green LED flickers during boot? If yes, connect a serial console (115200 baud, GPIO14/15, pins 8/10) or Ethernet and run `journalctl -u wpa_supplicant@wlan0 -b`. |
| `WRONG_KEY` / `4-Way Handshake failed` | Wrong `WIFI_PSK`. |
| SSH warns *host identification has changed* | Expected after re-flashing: `ssh-keygen -R <pi-ip>`. |
| bitbake: *User namespaces are not usable* | Apply the AppArmor profile above, or `sudo sysctl kernel.apparmor_restrict_unprivileged_userns=0`. |
| Build fails while fetching | Network hiccup. Run `bitbake plexus-image` again. |

## Security notes

This is a **development** configuration:

- `root` can log in with **no password**. Remove the `empty-root-password …`
  line from `plexus-image.bb` before putting the Pi on a network you don't control.
- The Wi-Fi password is stored in plain text, readable by root, in
  `/etc/wpa_supplicant/wpa_supplicant-wlan0.conf`. Anyone with the SD card can
  read it.
- The package feed is plain HTTP and unsigned. Use it on trusted networks only.

## Roadmap

- [ ] Wi-Fi configured at first boot from the boot partition, so release images carry no credentials
- [ ] Non-root user with `sudo`
- [ ] Bluetooth
- [ ] CI builds

## License

[MIT](LICENSE) © 2026 Harnish Patel. Upstream layers and the packages they
build keep their own licenses.
