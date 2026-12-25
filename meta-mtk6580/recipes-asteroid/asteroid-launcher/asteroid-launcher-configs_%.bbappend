FILESEXTRAPATHS:prepend:harmony := "${THISDIR}/asteroid-launcher-configs:"
SRC_URI:append:harmony = " file://booster-device.conf"

do_install:append:harmony() {
    install -d ${D}/usr/lib/systemd/user/booster-asteroid-qt6.service.d/
    install -m 0644 ${UNPACKDIR}/booster-device.conf ${D}/usr/lib/systemd/user/booster-asteroid-qt6.service.d/20-device.conf
}

FILES:${PN}:append:harmony = " /usr/lib/systemd/user/booster-asteroid-qt6.service.d/"
