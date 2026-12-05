FILESEXTRAPATHS:prepend:aurora := "${THISDIR}/asteroid-launcher-configs:"

SRC_URI:append:aurora = " file://61-aurora-crown.rules"

do_install:append:aurora() {
    install -d ${D}${nonarch_base_libdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/61-aurora-crown.rules ${D}${nonarch_base_libdir}/udev/rules.d/
}

FILES:${PN}:append:aurora = " ${nonarch_base_libdir}/udev/rules.d/61-aurora-crown.rules"
