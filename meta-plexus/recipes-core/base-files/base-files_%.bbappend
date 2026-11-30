# Login banner (shown on every SSH / console login).
do_install:append() {
    printf '\n  %s %s (%s)\n  Built by Harnish Patel\n\n' \
        "${DISTRO_NAME}" "${DISTRO_VERSION}" "${DISTRO_CODENAME}" > ${D}${sysconfdir}/motd
}
