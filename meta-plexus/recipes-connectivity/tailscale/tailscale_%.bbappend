# Tailscale writes its firewall rules through nftables (netlink) rather than
# calling the iptables tool, so it shares one firewall with the rest of the
# system and needs neither iptables nor the legacy xt_* kernel modules.
RDEPENDS:${PN}d:remove = "iptables"
RRECOMMENDS:${PN}d:remove = "kernel-module-xt-mark kernel-module-xt-masquerade kernel-module-xt-tcpudp"

do_install:append() {
    if [ -f ${D}${sysconfdir}/default/${BPN}d ]; then
        printf '\n# Use nftables, not the iptables tool, for firewall rules.\nTS_DEBUG_FIREWALL_MODE=nftables\n' \
            >> ${D}${sysconfdir}/default/${BPN}d
    fi
}
