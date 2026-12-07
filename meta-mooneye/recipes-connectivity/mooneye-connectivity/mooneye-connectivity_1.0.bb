DESCRIPTION = "Wi-Fi enabler and chip reset recovery for the MediaTek MT6630 in the TicWatch E/S"
PR = "r0"
SRC_URI = "file://mtk-functions \
           file://998-mtk-by-name.rules \
           file://wlan-assistant.service \
           file://mtk-wifi-enabler \
           file://mtk-wifi-enabler.service \
           file://90-mtk-reset.rules \
           file://mtk-reset-recover \
           file://mtk-reset-recover.service"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/Apache-2.0;md5=89aea4e17d99a7cacdbeed46a0096b10"
S = "${UNPACKDIR}"
PACKAGE_ARCH = "${MACHINE_ARCH}"
COMPATIBLE_MACHINE = "mooneye"

RDEPENDS:${PN} = "bluez5 connman-client iw"

do_install() {
    install -d ${D}${bindir}
    install -m 0755 mtk-wifi-enabler ${D}${bindir}
    install -m 0755 mtk-reset-recover ${D}${bindir}
    install -D -m 0644 mtk-functions ${D}${datadir}/mooneye-connectivity/mtk-functions

    install -d ${D}${sysconfdir}/udev/rules.d
    install -m 0644 998-mtk-by-name.rules ${D}${sysconfdir}/udev/rules.d/
    install -m 0644 90-mtk-reset.rules ${D}${sysconfdir}/udev/rules.d/

    install -d ${D}/etc/systemd/system/multi-user.target.wants/
    install -m 0644 wlan-assistant.service ${D}/etc/systemd/system/
    install -m 0644 mtk-wifi-enabler.service ${D}/etc/systemd/system/
    install -m 0644 mtk-reset-recover.service ${D}/etc/systemd/system/
    ln -s ../wlan-assistant.service ${D}/etc/systemd/system/multi-user.target.wants/wlan-assistant.service
    ln -s ../mtk-wifi-enabler.service ${D}/etc/systemd/system/multi-user.target.wants/mtk-wifi-enabler.service

    # systemd-resolved asserts ("ifindex > 0") on a link message the MediaTek
    # WLAN driver emits when wlan0 is created. Its restart then stops connman
    # (connman.service conflicts with systemd-resolved.service), which takes
    # usb0 down with it. connman already provides DNS, so mask resolved here.
    ln -s /dev/null ${D}/etc/systemd/system/systemd-resolved.service
}

FILES:${PN} = "${bindir} ${datadir}/mooneye-connectivity ${sysconfdir}/udev/rules.d /etc/systemd/system"
