FILESEXTRAPATHS:prepend:catshark := "${THISDIR}/files:"
SRC_URI:append:catshark = " file://binder.conf"

do_install:append:catshark() {
    install -d ${D}${sysconfdir}/ofono
    install -m 0644 ${UNPACKDIR}/binder.conf ${D}${sysconfdir}/ofono/binder.conf
}
