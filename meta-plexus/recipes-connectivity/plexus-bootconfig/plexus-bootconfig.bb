SUMMARY = "PlexusOS networking: Wi-Fi from the boot partition, wlan0 address, mDNS"
DESCRIPTION = "Like Raspberry Pi OS: put wpa_supplicant.conf on the boot \
partition and it is applied on the next boot. Images built with this carry \
no Wi-Fi credentials."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://plexus-bootconfig.sh \
           file://plexus-bootconfig.service \
           file://wpa_supplicant-wlan0.conf \
           file://mdns.conf \
           file://80-wired-mdns.conf"
S = "${UNPACKDIR}"

# wlan0 address. Default DHCP; for a static address set these in
# build/conf/auto.conf or local.conf (e.g. "192.168.1.50/24").
PLEXUS_WIFI_ADDRESS ??= ""
PLEXUS_WIFI_GATEWAY ??= ""
PLEXUS_WIFI_DNS ??= ""

inherit systemd allarch

SYSTEMD_SERVICE:${PN} = "plexus-bootconfig.service"
SYSTEMD_AUTO_ENABLE = "enable"

do_install() {
    install -D -m 0755 ${UNPACKDIR}/plexus-bootconfig.sh ${D}${sbindir}/plexus-bootconfig
    install -D -m 0644 ${UNPACKDIR}/plexus-bootconfig.service \
        ${D}${systemd_system_unitdir}/plexus-bootconfig.service

    # wpa_supplicant on wlan0: enabled, but skipped until a config exists.
    install -D -m 0644 ${UNPACKDIR}/wpa_supplicant-wlan0.conf \
        ${D}${systemd_system_unitdir}/wpa_supplicant@wlan0.service.d/plexus.conf
    install -d ${D}${sysconfdir}/systemd/system/multi-user.target.wants
    ln -s ${systemd_system_unitdir}/wpa_supplicant@.service \
        ${D}${sysconfdir}/systemd/system/multi-user.target.wants/wpa_supplicant@wlan0.service

    # systemd-networkd on wlan0: static if PLEXUS_WIFI_ADDRESS is set, else DHCP.
    # Route metric 20 keeps Ethernet (DHCP, metric 10) preferred when plugged in.
    install -d ${D}${sysconfdir}/systemd/network
    net=${D}${sysconfdir}/systemd/network/25-wlan0.network
    printf '[Match]\nName=wlan0\n\n[Network]\nMulticastDNS=yes\n' > $net
    if [ -n "${PLEXUS_WIFI_ADDRESS}" ]; then
        printf 'Address=%s\n' "${PLEXUS_WIFI_ADDRESS}" >> $net
        for dns in ${PLEXUS_WIFI_DNS}; do printf 'DNS=%s\n' "$dns" >> $net; done
        printf '\n[Route]\nGateway=%s\nMetric=20\n' "${PLEXUS_WIFI_GATEWAY}" >> $net
    else
        printf 'DHCP=yes\n\n[DHCP]\nRouteMetric=20\n' >> $net
    fi

    # mDNS: the Pi answers to <hostname>.local (wlan0 above, Ethernet here).
    install -D -m 0644 ${UNPACKDIR}/mdns.conf \
        ${D}${sysconfdir}/systemd/resolved.conf.d/mdns.conf
    install -D -m 0644 ${UNPACKDIR}/80-wired-mdns.conf \
        ${D}${sysconfdir}/systemd/network/80-wired.network.d/mdns.conf
}

FILES:${PN} += "${systemd_system_unitdir} ${sysconfdir}"

RDEPENDS:${PN} = "wpa-supplicant"
