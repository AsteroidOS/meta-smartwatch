do_install:append:pike() {
    install -d ${D}/usr/share/
    install -m 0755 ${UNPACKDIR}/psplash-img-240-132.gif ${D}/usr/share/psplash.gif
}
