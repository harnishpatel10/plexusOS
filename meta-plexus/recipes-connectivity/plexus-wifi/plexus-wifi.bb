SUMMARY = "PlexusOS Wi-Fi: joins one WPA2 network on boot (wlan0, DHCP)"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

# Only installs config files, so no compiler needed.
INHIBIT_DEFAULT_DEPS = "1"

# Set these in build/conf/local.conf (never in this layer, so they stay out of git).
WIFI_SSID ??= ""
WIFI_PSK ??= ""
WIFI_COUNTRY ??= "US"

# Static IPv4 on wlan0. Override any of these in local.conf;
# set WIFI_ADDRESS = "" there to go back to DHCP.
WIFI_ADDRESS ??= "192.168.0.157/24"
WIFI_GATEWAY ??= "192.168.0.1"
WIFI_DNS ??= "192.168.0.1 1.1.1.1"

RDEPENDS:${PN} = "wpa-supplicant"

python do_install() {
    import os

    ssid = d.getVar("WIFI_SSID")
    psk = d.getVar("WIFI_PSK")
    country = d.getVar("WIFI_COUNTRY")
    if not ssid or not psk:
        bb.fatal("Set WIFI_SSID and WIFI_PSK in build/conf/local.conf")
    if '"' in ssid or '"' in psk:
        bb.fatal('WIFI_SSID / WIFI_PSK cannot contain a double quote (")')
    if not 8 <= len(psk) <= 63:
        bb.fatal("WIFI_PSK must be 8-63 characters (WPA2 rule)")

    dest = d.getVar("D")
    etc = dest + d.getVar("sysconfdir")

    # wpa_supplicant@wlan0.service reads /etc/wpa_supplicant/wpa_supplicant-wlan0.conf
    bb.utils.mkdirhier(etc + "/wpa_supplicant")
    conf = etc + "/wpa_supplicant/wpa_supplicant-wlan0.conf"
    with open(conf, "w") as f:
        f.write("ctrl_interface=/run/wpa_supplicant\n")
        f.write("country=%s\n\n" % country)
        f.write("network={\n")
        f.write('    ssid="%s"\n' % ssid)
        f.write('    psk="%s"\n' % psk)
        f.write("}\n")
    os.chmod(conf, 0o600)

    # systemd-networkd on wlan0: static if WIFI_ADDRESS is set, else DHCP.
    # Route metric 20 keeps Ethernet (DHCP, metric 10) preferred when plugged in.
    address = d.getVar("WIFI_ADDRESS")
    bb.utils.mkdirhier(etc + "/systemd/network")
    with open(etc + "/systemd/network/25-wlan0.network", "w") as f:
        f.write("[Match]\nName=wlan0\n\n[Network]\n")
        if address:
            f.write("Address=%s\n" % address)
            for dns in (d.getVar("WIFI_DNS") or "").split():
                f.write("DNS=%s\n" % dns)
            f.write("\n[Route]\nGateway=%s\nMetric=20\n" % d.getVar("WIFI_GATEWAY"))
        else:
            f.write("DHCP=yes\n\n[DHCP]\nRouteMetric=20\n")

    # Start wpa_supplicant on wlan0 at boot.
    wants = etc + "/systemd/system/multi-user.target.wants"
    bb.utils.mkdirhier(wants)
    os.symlink(d.getVar("systemd_system_unitdir") + "/wpa_supplicant@.service",
               wants + "/wpa_supplicant@wlan0.service")
}

FILES:${PN} = "${sysconfdir}"
