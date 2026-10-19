FILESEXTRAPATHS:prepend:msm8226-mainline := "${THISDIR}/systemd-conf:"

SRC_URI:append:msm8226-mainline = " file://hw-watchdog.conf"

do_install:append:msm8226-mainline() {
    install -d ${D}${sysconfdir}/systemd/system.conf.d
    install -m 0644 ${UNPACKDIR}/hw-watchdog.conf \
        ${D}${sysconfdir}/systemd/system.conf.d/10-hw-watchdog.conf
}

FILES:${PN}:append:msm8226-mainline = " ${sysconfdir}/systemd/system.conf.d"
