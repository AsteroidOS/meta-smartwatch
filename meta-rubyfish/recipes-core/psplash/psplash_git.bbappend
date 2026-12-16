do_install:append:rubyfish() {
    install -d ${D}/usr/share/
    install -m 0755 ${UNPACKDIR}/psplash-img-454-250.gif ${D}/usr/share/psplash.gif
}
