# Keep raw cellular interfaces out of ConnMan's Ethernet discovery.
do_install:append:catshark() {
    sed -i 's/^NetworkInterfaceBlacklist=.*/&,rmnet/' \
        ${D}${sysconfdir}/connman/main.conf
}
