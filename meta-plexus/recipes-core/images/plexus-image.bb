SUMMARY = "PlexusOS minimal image for Raspberry Pi 4B"
LICENSE = "MIT"

inherit core-image

# Smallest bootable system + SSH (key-only, see dropbear_%.bbappend).
IMAGE_INSTALL = "packagegroup-core-boot ${CORE_IMAGE_EXTRA_INSTALL}"
IMAGE_FEATURES += "ssh-server-dropbear"

# apt + dpkg on the device (packages come from PACKAGE_FEED_URIS, see distro conf).
IMAGE_FEATURES += "package-management"

# Wi-Fi: Pi 4B radio firmware. plexus-bootconfig sets up Wi-Fi from
# wpa_supplicant.conf on the boot partition, like Raspberry Pi OS.
IMAGE_INSTALL += "linux-firmware-rpidistro-bcm43455 plexus-bootconfig"

# Wi-Fi driver. packagegroup-core-boot installs no kernel modules, so without
# these wlan0 never appears. brcmfmac pulls in brcmutil + cfg80211; -cyw is the
# vendor module for the Pi's Cypress chip. regdb lets the country= setting take effect.
IMAGE_INSTALL += "kernel-module-brcmfmac kernel-module-brcmfmac-cyw wireless-regdb-static"

# Bluetooth: firmware patch for the Pi 4B's BCM4345C0 radio. Without it the
# kernel logs "BCM: firmware Patch file not found" at every boot and the chip
# runs its older built-in ROM firmware.
IMAGE_INSTALL += "bluez-firmware-rpidistro-bcm4345c0-hcd"

# On-device C/C++ development: g++/gcc (GCC), binutils, headers, make; and nano.
# The -symlinks packages provide the plain g++/gcc/cpp/c++ command names.
IMAGE_INSTALL += "g++ g++-symlinks gcc-symlinks cpp-symlinks binutils \
                  libstdc++-dev libc6-dev make nano"

# Base system, like Raspberry Pi OS Lite:
# GNU userland instead of BusyBox's cut-down commands (same flags as Pi OS/Ubuntu).
IMAGE_INSTALL += "coreutils findutils grep sed gawk diffutils procps psmisc \
                  util-linux iproute2 iproute2-ss less tar gzip xz which \
                  bash-completion"
# Everyday tools.
IMAGE_INSTALL += "curl htop tmux git rsync file usbutils"
# Time zones (timedatectl set-timezone), sftp-server for scp/sftp/VS Code Remote,
# Pi tools (vcgencmd, pinctrl), zram compressed swap.
IMAGE_INSTALL += "tzdata openssh-sftp-server raspi-utils zram bash"
# Hardware groups + udev rules (vcgencmd, GPIO, I2C, SPI without sudo);
# camera/codec drivers blacklisted to save RAM.
IMAGE_INSTALL += "plexus-hwaccess"
# All kernel modules (USB serial, exFAT, SPI, audio, tun, ...). Disk only:
# modules load when hardware needs them.
IMAGE_INSTALL += "kernel-modules"

# First boot: grow the root partition + filesystem to fill the SD card.
IMAGE_INSTALL += "plexus-growfs"

# Tailscale VPN (tailscaled starts at boot; run "sudo tailscale up" once per
# device to log in). Its firewall rules go into nftables, see
# tailscale_%.bbappend; the nft tool is here for inspecting and writing rules.
IMAGE_INSTALL += "tailscale tailscaled nftables"

# Login user with sudo, from build/conf/auto.conf (git-ignored):
#   PLEXUS_USER, PLEXUS_USER_FULLNAME, PLEXUS_USER_PASSWORD_HASH (openssl passwd -6),
#   PLEXUS_USER_SSH_KEY (public keys for ~/.ssh/authorized_keys; separate several with ";")
# No user is added when PLEXUS_USER is unset. Members of "wheel" may use sudo;
# the other groups give hardware access, like Raspberry Pi OS's default user.
# Root has no password (locked) and can't log in over SSH: use sudo.
PLEXUS_USER ??= ""
PLEXUS_USER_FULLNAME ??= ""
PLEXUS_USER_PASSWORD_HASH ??= ""
PLEXUS_USER_SSH_KEY ??= ""
IMAGE_INSTALL += "sudo"

inherit extrausers
# extrausers expands this inside a double-quoted shell string, so the "$" in
# the crypt hash must be escaped.
PLEXUS_USER_HASH_ESCAPED = "${@d.getVar('PLEXUS_USER_PASSWORD_HASH').replace('$', '\\$')}"
EXTRA_USERS_PARAMS = "${@'useradd -m -s ${base_bindir}/bash -G wheel,video,gpio,i2c,spi,dialout,audio,input -c \'%s\' -p \'%s\' %s;' % (d.getVar('PLEXUS_USER_FULLNAME'), d.getVar('PLEXUS_USER_HASH_ESCAPED'), d.getVar('PLEXUS_USER')) if d.getVar('PLEXUS_USER') else ''}"

ROOTFS_POSTPROCESS_COMMAND += "plexus_sudo_wheel; plexus_ssh_key; plexus_check_login;"
plexus_sudo_wheel() {
    install -d -m 0750 ${IMAGE_ROOTFS}${sysconfdir}/sudoers.d
    echo '%wheel ALL=(ALL:ALL) ALL' > ${IMAGE_ROOTFS}${sysconfdir}/sudoers.d/10-wheel
    chmod 0440 ${IMAGE_ROOTFS}${sysconfdir}/sudoers.d/10-wheel
}

# Fail the build rather than ship an image nobody can SSH into. dropbear
# refuses users whose shell isn't listed verbatim in /etc/shells
# (/bin/bash != /usr/bin/bash, even though /bin -> usr/bin).
plexus_check_login() {
    [ -n "${PLEXUS_USER}" ] || return 0
    shell=$(awk -F: '$1 == "${PLEXUS_USER}" { print $7 }' ${IMAGE_ROOTFS}/etc/passwd)
    [ -n "$shell" ] || bbfatal "${PLEXUS_USER} is missing from /etc/passwd"
    grep -qx "$shell" ${IMAGE_ROOTFS}/etc/shells || \
        bbfatal "${PLEXUS_USER}'s shell $shell is not in /etc/shells: dropbear would refuse SSH logins"
    [ -s ${IMAGE_ROOTFS}/home/${PLEXUS_USER}/.ssh/authorized_keys ] || \
        bbfatal "${PLEXUS_USER} has no SSH key (set PLEXUS_USER_SSH_KEY): nobody could log in over SSH"
}

plexus_ssh_key() {
    if [ -n "${PLEXUS_USER}" ] && [ -n "${PLEXUS_USER_SSH_KEY}" ]; then
        home=${IMAGE_ROOTFS}/home/${PLEXUS_USER}
        ids=$(awk -F: '$1 == "${PLEXUS_USER}" { print $3 ":" $4 }' ${IMAGE_ROOTFS}/etc/passwd)
        install -d -m 0700 $home/.ssh
        # One key per line; ";" separates keys in the setting.
        echo "${PLEXUS_USER_SSH_KEY}" | tr ';' '\n' | sed 's/^[[:space:]]*//; s/[[:space:]]*$//; /^$/d' > $home/.ssh/authorized_keys
        chmod 0600 $home/.ssh/authorized_keys
        chown -R $ids $home/.ssh
    fi
}

# One compressed SD-card image (Pi Imager reads .xz) + bmap for bmaptool.
IMAGE_FSTYPES = "wic.xz wic.bmap"
