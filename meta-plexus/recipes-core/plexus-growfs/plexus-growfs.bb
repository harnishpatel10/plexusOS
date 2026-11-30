SUMMARY = "PlexusOS: grow the root partition to fill the SD card on first boot"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://plexus-growfs.sh \
           file://plexus-growfs.service"
S = "${UNPACKDIR}"

inherit systemd allarch

SYSTEMD_SERVICE:${PN} = "plexus-growfs.service"
SYSTEMD_AUTO_ENABLE = "enable"

do_install() {
    install -D -m 0755 ${UNPACKDIR}/plexus-growfs.sh ${D}${sbindir}/plexus-growfs
    install -D -m 0644 ${UNPACKDIR}/plexus-growfs.service \
        ${D}${systemd_system_unitdir}/plexus-growfs.service
}

RDEPENDS:${PN} = "util-linux-sfdisk util-linux-partx e2fsprogs-resize2fs"
