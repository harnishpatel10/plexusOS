SUMMARY = "PlexusOS: hardware access groups (vcgencmd, GPIO, I2C, SPI) and module policy"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://99-plexus-hwaccess.rules \
           file://plexus-no-camera.conf"
S = "${UNPACKDIR}"

inherit allarch useradd

# gpio/i2c/spi don't exist in base-passwd (video, audio, dialout, input do).
USERADD_PACKAGES = "${PN}"
GROUPADD_PARAM:${PN} = "-r gpio; -r i2c; -r spi"

do_install() {
    install -D -m 0644 ${UNPACKDIR}/99-plexus-hwaccess.rules \
        ${D}${nonarch_base_libdir}/udev/rules.d/99-plexus-hwaccess.rules
    install -D -m 0644 ${UNPACKDIR}/plexus-no-camera.conf \
        ${D}${sysconfdir}/modprobe.d/plexus-no-camera.conf
}

FILES:${PN} = "${nonarch_base_libdir}/udev/rules.d ${sysconfdir}/modprobe.d"
