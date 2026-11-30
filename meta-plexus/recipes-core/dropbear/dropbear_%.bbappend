# SSH is key-only: -s disables password logins, -w disables root logins.
# Log in as PLEXUS_USER with the key from PLEXUS_USER_SSH_KEY (auto.conf).
do_install:append() {
    sed -i 's/^DROPBEAR_EXTRA_ARGS=.*/DROPBEAR_EXTRA_ARGS="-w -s"/' ${D}${sysconfdir}/default/dropbear
    grep -q '^DROPBEAR_EXTRA_ARGS="-w -s"$' ${D}${sysconfdir}/default/dropbear
}
