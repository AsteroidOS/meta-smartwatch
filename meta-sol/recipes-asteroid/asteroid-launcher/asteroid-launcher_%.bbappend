FILESEXTRAPATHS:prepend:sol := "${THISDIR}/files:"

SRC_URI:append:sol = " file://50-sol-launcher-restart.conf"

do_install:append:sol() {
    install -d ${D}${systemd_user_unitdir}/asteroid-launcher.service.d
    install -m 0644 ${UNPACKDIR}/50-sol-launcher-restart.conf \
        ${D}${systemd_user_unitdir}/asteroid-launcher.service.d/50-sol-launcher-restart.conf
}

FILES:${PN}:append:sol = " ${systemd_user_unitdir}/asteroid-launcher.service.d"
