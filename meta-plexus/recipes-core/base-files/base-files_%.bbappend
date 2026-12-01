# Login banner (shown on every SSH / console login).
do_install:append() {
    printf '\n  %s %s (%s)\n  Built by Harnish Patel <harnishpatel1998@gmail.com>\n\n' \
        "${DISTRO_NAME}" "${DISTRO_VERSION}" "${DISTRO_CODENAME}" > ${D}${sysconfdir}/motd

    # UTF-8 by default. glibc has C.UTF-8 built in, so no locale packages are
    # needed. dropbear doesn't forward the client's LANG, so set it for login
    # shells (profile.d) and for systemd services (locale.conf).
    install -d ${D}${sysconfdir}/profile.d
    cat > ${D}${sysconfdir}/profile.d/plexus-locale.sh <<'EOF'
# Default to UTF-8 (tools like btop need it). Keeps any UTF-8 LANG already set.
case "$LANG" in
    *UTF-8*|*utf8*) ;;
    *) LANG=C.UTF-8 ;;
esac
export LANG
EOF
    echo 'LANG=C.UTF-8' > ${D}${sysconfdir}/locale.conf

    # Admin commands (ip, fdisk, ...) live in /usr/sbin and /sbin. The stock
    # profile only adds those for root; add them for every user, like Debian.
    cat > ${D}${sysconfdir}/profile.d/plexus-path.sh <<'EOF'
case ":$PATH:" in
    *:/usr/sbin:*) ;;
    *) PATH=$PATH:/usr/local/sbin:/usr/sbin:/sbin ;;
esac
export PATH
EOF
}
