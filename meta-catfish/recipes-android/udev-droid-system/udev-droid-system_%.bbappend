FILESEXTRAPATHS:prepend:catshark := "${THISDIR}/files:"
SRC_URI:append:catshark = " file://999-catshark-radio.rules"

do_install:append:catshark() {
    install -m 0644 ${UNPACKDIR}/999-catshark-radio.rules ${D}${nonarch_base_libdir}/udev/rules.d/
}
