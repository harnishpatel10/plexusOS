# Rules for Claude Code (or any automation) working in this repo

- **Never flash an image.** Don't run Pi Imager, `dd`, `bmaptool`, or write to
  any `/dev/sd*` / `/dev/mmcblk*` device. Flashing is always done by a human.
- **Never print, log or commit the Wi-Fi password.** It lives only in
  `build/conf/local.conf`, which is git-ignored. Don't open or print that file.
- **Never publish an image that contains Wi-Fi credentials.** `release.sh`
  checks for this; don't bypass it.
- Ask before any `sudo` command.
- Build on the VM's own disk, never on the macOS shared folder
  (`/media/share`): it is case-insensitive and breaks Yocto.
- Prefer changes in `meta-plexus/` or `local.conf`. Never edit the upstream
  layers under `layers/`.
