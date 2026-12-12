FILESEXTRAPATHS:prepend:rinato := "${THISDIR}/usb-moded:"

SRC_URI:append:rinato = " file://30-rinato.ini"

do_install:append:rinato() {
    install -m 644 ${UNPACKDIR}/30-rinato.ini ${D}/usr/share/usb-moded/asteroid/conf.d/30-rinato.ini
}
