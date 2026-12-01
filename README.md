<div align="center">

# PlexusOS

### Every byte accounted for.

**A lean, secure, reproducible Linux for the Raspberry Pi 4, built from source with Yocto.**

[![Yocto](https://img.shields.io/badge/Yocto-6.0_Wrynose_LTS-0a72b8?style=flat-square)](https://www.yoctoproject.org/)
[![Kernel](https://img.shields.io/badge/Linux-6.18-f4c20d?style=flat-square&logo=linux&logoColor=black)](#)
[![Board](https://img.shields.io/badge/Raspberry_Pi-4B-c51a4a?style=flat-square&logo=raspberrypi&logoColor=white)](https://www.raspberrypi.com/products/raspberry-pi-4-model-b/)
[![Arch](https://img.shields.io/badge/arch-aarch64-555?style=flat-square)](#)
[![Tailscale](https://img.shields.io/badge/remote-Tailscale-242424?style=flat-square&logo=tailscale&logoColor=white)](https://tailscale.com)
[![License](https://img.shields.io/badge/license-MIT-22863a?style=flat-square)](LICENSE)

[**Download**](../../releases) · [**Guide**](docs/GUIDE.md) · [**Why**](#why-plexusos) · [**Use cases**](#what-you-can-build) · [**Roadmap**](#roadmap)

</div>

```text
$ ssh plexus

  PlexusOS 0.1 (genesis)

you@plexus:~$ free -h | grep Mem
Mem:           1.8Gi       152Mi       1.5Gi
```

---

## What is PlexusOS?

PlexusOS is a custom Linux distribution for the Raspberry Pi 4. It is **not**
a trimmed-down Raspberry Pi OS. It is assembled from source with the
[Yocto Project](https://www.yoctoproject.org/), the build system behind the
operating systems in routers, cars, medical devices and industrial
controllers.

Flash it, drop your Wi-Fi details on the SD card, and in about 30 seconds you
have a quiet, headless Linux box that you can SSH into from your desk or from
anywhere over Tailscale. It feels familiar, with GNU tools, `apt`, `sudo` and
`vcgencmd`, yet every package on it is there because a line of config put it
there.

<table>
<tr>
<td align="center"><b>~150 MB</b><br><sub>RAM at idle</sub></td>
<td align="center"><b>~30 s</b><br><sub>power-on to SSH</sub></td>
<td align="center"><b>142 MB</b><br><sub>download</sub></td>
<td align="center"><b>12</b><br><sub>running services</sub></td>
<td align="center"><b>0</b><br><sub>passwords accepted over SSH</sub></td>
</tr>
</table>

## Why PlexusOS?

General-purpose distributions are built to suit everyone, so every device
inherits software it never uses: more to patch, more services listening, more
to go wrong, and no exact record of what is inside.

Embedded products are built the other way round. You start from nothing, add
only what the device needs, and you can rebuild the identical system years
later. PlexusOS brings that discipline to the Raspberry Pi.

|  | PlexusOS | Typical general-purpose image |
|---|---|---|
| **Contents** | Only what `meta-plexus` lists, built from source | Whatever the image ships with |
| **Rebuild** | One command reproduces the image | Reinstall, then repeat the manual steps |
| **SSH** | Keys only, root login disabled | Often password-based |
| **Wi-Fi password** | Never stored in the image | Depends on how the card was prepared |
| **Remote access** | Tailscale built in | Install and configure yourself |
| **Firewall** | nftables from day one | Usually added later |
| **Customise** | Edit a text file, rebuild in minutes | Change the running system by hand |

## Features

- 🔐 **Secure by default.** Key-only SSH, root locked, `sudo` for admin work, and
  images that carry no Wi-Fi credentials.
- 🌍 **Reachable anywhere.** Tailscale is built in, so you don't need port
  forwarding or a static IP.
- 📶 **Pi-style setup.** Put `wpa_supplicant.conf` on the boot drive and the Pi
  joins your Wi-Fi. It answers to `plexus.local`.
- 🧰 **Familiar tools.** GNU userland, `bash`, `apt`/`dpkg`, `git`, `tmux`,
  `htop`, `curl`, `nano`.
- 🛠️ **Develop on the device.** `gcc`/`g++` 15 and `make` are on board.
- 🔌 **Hardware-ready.** GPIO, I2C, SPI and `vcgencmd` work without `sudo`.
- 🌡️ **Silent when idle.** The case fan only spins above 70 °C.
- 💾 **Kind to SD cards.** Logs live in RAM, zram provides compressed swap, and
  the filesystem grows to fill the card on first boot.

## What you can build

| | |
|---|---|
| 🏠 **Home server** | Backups, file sync, scripts or a small web service, reachable from anywhere over Tailscale. |
| 📡 **IoT and sensors** | Data loggers, weather stations and home automation over GPIO, I2C and SPI. |
| 🤖 **Robotics** | A lean, predictable base that leaves CPU and RAM for your control code. |
| 💻 **Embedded C/C++** | Write, compile and run on the Pi itself, or cross-compile with Yocto. |
| 🎓 **Learning embedded Linux** | A real, small Yocto distribution to study boot, kernel, systemd and packaging end to end. |
| 🚀 **Product prototypes** | Branch off `main`, add your application, and ship a reproducible, flashable appliance image. |

## How it is built

PlexusOS is a thin layer on top of proven upstream layers. Your project sits
on top as its own branch.

```mermaid
flowchart TB
    P["Your project<br/><sub>a branch off main</sub>"]
    M["meta-plexus<br/><sub>distro, image, login, Wi-Fi, fan, Tailscale</sub>"]
    U["meta-raspberrypi · meta-oe · meta-networking<br/><sub>board support and extra packages</sub>"]
    C["OpenEmbedded-Core · Poky<br/><sub>toolchain, systemd, base system</sub>"]
    H["Raspberry Pi 4 · Linux 6.18 · aarch64"]
    P --> M --> U --> C --> H
```

## Quick start

1. **Download** the latest image from [Releases](../../releases) and flash it with
   [Raspberry Pi Imager](https://www.raspberrypi.com/software/) (*Use custom*).
2. **Add Wi-Fi.** Put a `wpa_supplicant.conf` with your network on the card's
   **boot** drive.
3. **Boot and connect** with `ssh <user>@plexus.local`.

> [!TIP]
> Building your own image, setting your login user, installing packages,
> Tailscale and troubleshooting are all in the **[guide](docs/GUIDE.md)**.

## Roadmap

- [x] Wi-Fi from the boot partition, with no credentials in images
- [x] Login user with `sudo` and key-only SSH
- [x] Tailscale remote access
- [x] Temperature-controlled case fan
- [ ] Firewall rules for incoming connections
- [ ] Wi-Fi managed with `iwd` / `iwctl`
- [ ] Bluetooth
- [ ] CI builds and signed releases

## Contributing

Issues and pull requests are welcome. Keep changes in `meta-plexus/`, never in
the upstream layers, and explain *why* a package belongs in the base image.

## Author

Created and maintained by **Harnish Patel**.

📧 [harnishpatel1998@gmail.com](mailto:harnishpatel1998@gmail.com) · 🐙 [@harnishpatel10](https://github.com/harnishpatel10)

Questions, ideas or a project built on PlexusOS? Open an issue or send an email.

## License

[MIT](LICENSE) © 2026 Harnish Patel &lt;harnishpatel1998@gmail.com&gt;. Upstream layers and the packages they
build keep their own licenses.

<div align="center"><sub>Built with Yocto, for people who like to know what's running.</sub></div>
