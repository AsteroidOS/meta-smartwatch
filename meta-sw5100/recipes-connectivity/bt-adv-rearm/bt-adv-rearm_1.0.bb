SUMMARY = "Re-register BLE advertising after Bluetooth is switched on"
DESCRIPTION = "Switching Bluetooth off and on leaves the watch invisible: the \
HCI Reset at power-off wipes the controller's advertising set, the kernel's \
power-on path gets 0x42 Unknown Advertising Identifier for handle 1, and the set \
is never created again. This restarts asteroid-btsyncd whenever the adapter's \
Powered property turns true, which registers the advertisement anew. \
Device-side workaround for a fault in shared code."

LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-3.0-only;md5=c79ff39f19dfec6d293b95dea7b07891"

COMPATIBLE_MACHINE = "sw5100"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit systemd

SRC_URI = "file://bt-adv-rearm.sh \
           file://bt-adv-rearm.service"

S = "${UNPACKDIR}"

# dbus-monitor is packaged in dbus-tools.
RDEPENDS:${PN} = "dbus-tools bluez5"

RREPLACES:${PN} = "aurora-bt-adv-rearm"
RCONFLICTS:${PN} = "aurora-bt-adv-rearm"

do_install() {
    install -d ${D}${libexecdir}
    install -m 0755 ${UNPACKDIR}/bt-adv-rearm.sh ${D}${libexecdir}/bt-adv-rearm

    install -d ${D}${systemd_unitdir}/system
    install -m 0644 ${UNPACKDIR}/bt-adv-rearm.service \
        ${D}${systemd_unitdir}/system/bt-adv-rearm.service
}

SYSTEMD_SERVICE:${PN} = "bt-adv-rearm.service"
SYSTEMD_AUTO_ENABLE:${PN} = "enable"

FILES:${PN} = "${libexecdir}/bt-adv-rearm \
               ${systemd_unitdir}/system/bt-adv-rearm.service"
