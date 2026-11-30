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
joins your Wi-Fi and accepts SSH within about 30 seconds. Like Raspberry Pi OS,
you set up Wi-Fi by dropping a `wpa_supplicant.conf` on the SD card after flashing. It is built from
source with the Yocto Project, so every byte on the SD card is accounted for
and the whole OS is described by one small layer, `meta-plexus`.

| | |
|---|---|
| **Base** | Yocto Project 6.0 "Wrynose" LTS (`yocto-6.0.4`) + `meta-raspberrypi` + `meta-oe` |
| **Kernel** | Linux 6.18 (Raspberry Pi fork), 64-bit |
| **Init** | systemd, systemd-networkd, journald (logs in RAM) |
| **Networking** | Wi-Fi (WPA2/WPA3-transition) and Ethernet; DHCP or static; answers to `plexus.local` (mDNS) |
| **Remote access** | SSH (dropbear), key-only; login user with `sudo`, root locked |
| **Packages** | `.deb`, with `apt` and `dpkg` on the device |
| **Userland** | GNU coreutils, grep, sed, gawk, findutils, procps, util-linux, iproute2, bash + completion |
| **Tools** | `curl`, `git`, `htop`, `tmux`, `rsync`, `nano`, `vcgencmd`/`pinctrl`, `lsusb`, `sftp-server` |
| **Development** | `g++`/`gcc` 15 (C++20), `make` on the device |
| **Memory** | ~70 MB RAM used at idle; zram compressed swap |
| **Image size** | ~128 MB compressed, ~530 MB installed; the root filesystem grows to fill the SD card on first boot |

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

## Quick start

1. **Flash.** Open [Raspberry Pi Imager](https://www.raspberrypi.com/software/),
   choose **Choose OS → Use custom**, and pick the `.img.xz` file.
   Skip Imager's *OS customisation*: it only applies to Raspberry Pi OS.
2. **Add Wi-Fi.** Re-insert the card in your computer. A drive named
   **boot** appears. Create `wpa_supplicant.conf` in it:
   ```
   country=US
   network={
       ssid="YourNetworkName"
       psk="YourPassword"
   }
   ```
   Set `country` to your two-letter country code. A `wpa_supplicant.conf`
   made for Raspberry Pi OS also works. Skip this step for Ethernet only.
3. **Boot.** Insert the card and power on. The Pi applies the file, deletes
   it from the boot partition, and is ready in about 30 s. Find its address
   on your router's client list.
4. **Connect** with the SSH key you set in `PLEXUS_USER_SSH_KEY`
   (see [Login user](#login-user)):
   ```bash
   ssh <user>@plexus.local   # or <user>@<pi-ip>; key-only, no passwords
   ```
   You'll see:
   ```
     PlexusOS 0.1 (genesis)
     Built by Harnish Patel
   ```
5. **Check it.**
   ```bash
   cat /etc/os-release                      # NAME="PlexusOS"
   networkctl                               # wlan0: routable
   systemctl status wpa_supplicant@wlan0    # active (running)
   ```

To change Wi-Fi later, put a new `wpa_supplicant.conf` on the boot partition
(or edit `/etc/wpa_supplicant/wpa_supplicant-wlan0.conf` on the Pi) and reboot.
For a fixed address, set a DHCP reservation for the Pi on your router.

Tip: add an alias to `~/.ssh/config` on your computer so `ssh plexus` works:

```
Host plexus
    HostName <pi-ip>
    User <user>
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

### 3. Build

```bash
source layers/openembedded-core/oe-init-build-env build
bitbake plexus-image
```

The image is written to
`build/tmp/deploy/images/raspberrypi4-64/plexus-image-raspberrypi4-64.rootfs.wic.xz`.
Copy it with `cp -L`: the file is a symlink. Flash it, then follow
[Quick start](#quick-start) from step 2.

## Configuration

### Login user

SSH is **key-only** and **root can't log in** (root has no password; use
`sudo`). Set your user in `build/conf/auto.conf` (bitbake reads it
automatically, and `build/` is git-ignored):

```
PLEXUS_USER = "alice"
PLEXUS_USER_FULLNAME = "Alice Example"
PLEXUS_USER_PASSWORD_HASH = "<output of: openssl passwd -6>"
PLEXUS_USER_SSH_KEY = "<contents of ~/.ssh/id_ed25519.pub>"

# Optional: static IPv4 on wlan0 (default DHCP)
PLEXUS_WIFI_ADDRESS = "192.168.1.50/24"
PLEXUS_WIFI_GATEWAY = "192.168.1.1"
PLEXUS_WIFI_DNS = "192.168.1.1 1.1.1.1"
```

The user is in the `wheel` group, which may use `sudo`, and in `video`, `gpio`,
`i2c`, `spi`, `dialout`, `audio` and `input` for hardware access (`vcgencmd`,
GPIO, USB serial, ...) without `sudo`. The password is used
for `sudo` and the serial console, never for SSH. Only its hash is stored.

> [!WARNING]
> Without `PLEXUS_USER` and `PLEXUS_USER_SSH_KEY` nobody can log in over SSH.

### Build settings

Set these in `build/conf/local.conf` and re-run `bitbake plexus-image`. Only the
affected recipes rebuild.

| Variable | Default | Meaning |
|---|---|---|
| `PACKAGE_FEED_URIS` | `http://192.168.0.178:8000` | `apt` repository the device uses (your build machine) |
| `BB_NUMBER_THREADS` / `PARALLEL_MAKE` | `4` / `-j 4` | Build parallelism. Raise these on hosts with more RAM. |

The feed address matches the author's LAN. Override it for yours.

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
    │   ├── images/plexus-image.bb             # what goes into the image, login user + sudo
    │   ├── base-files/base-files_%.bbappend   # login banner
    │   ├── plexus-growfs/                     # first boot: grow root to fill the card
    │   └── os-release/os-release.bbappend     # /etc/os-release fields
    ├── recipes-bsp/
    │   └── plexus-hwaccess/                   # hardware groups, udev rules, no camera drivers
    └── recipes-connectivity/
        └── plexus-bootconfig/                 # Wi-Fi from the boot partition
```

## Troubleshooting

| Symptom | Check |
|---|---|
| Pi not on the network | Green LED flickers during boot? If yes, connect a serial console (115200 baud, GPIO14/15, pins 8/10) or Ethernet and run `journalctl -u plexus-bootconfig -u wpa_supplicant@wlan0 -b`. Check the file is named exactly `wpa_supplicant.conf` (not `.conf.txt`). |
| `WRONG_KEY` / `4-Way Handshake failed` | Wrong `psk` in `wpa_supplicant.conf`. |
| SSH warns *host identification has changed* | Expected after re-flashing: `ssh-keygen -R <pi-ip>`. |
| bitbake: *User namespaces are not usable* | Apply the AppArmor profile above, or `sudo sysctl kernel.apparmor_restrict_unprivileged_userns=0`. |
| Build fails while fetching | Network hiccup. Run `bitbake plexus-image` again. |

## Security notes

Things to know:

- SSH accepts keys only; password and root logins are refused. Root's
  password is locked, so `sudo` is the only way to root.
- The Wi-Fi password is stored in plain text, readable by root, in
  `/etc/wpa_supplicant/wpa_supplicant-wlan0.conf`. Anyone with the SD card can
  read it. Images contain no Wi-Fi credentials, but builds with a login user
  contain its password hash and public key: don't publish those.
- The package feed is plain HTTP and unsigned. Use it on trusted networks only.

## Roadmap

- [x] Wi-Fi configured from the boot partition, so release images carry no credentials
- [ ] Tailscale
- [x] Non-root user with `sudo` (`build/conf/auto.conf`)
- [ ] Bluetooth
- [ ] CI builds

## License

[MIT](LICENSE) © 2026 Harnish Patel. Upstream layers and the packages they
build keep their own licenses.
