FILESEXTRAPATHS:prepend:sol := "${THISDIR}/asteroid-launcher-configs:"

SRC_URI:append:sol = " file://61-sol-crown.rules"

do_install:append:sol() {
    install -d ${D}${nonarch_base_libdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/61-sol-crown.rules ${D}${nonarch_base_libdir}/udev/rules.d/
}

FILES:${PN}:append:sol = " ${nonarch_base_libdir}/udev/rules.d/61-sol-crown.rules"
