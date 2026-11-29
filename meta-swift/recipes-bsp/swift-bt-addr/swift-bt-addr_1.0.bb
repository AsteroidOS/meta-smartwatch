SUMMARY = "Give swift's WCNSS Bluetooth its factory address"
DESCRIPTION = "WCNSS starts with a placeholder Bluetooth address. When hci0 appears, this reads the factory \
address from bt_nv.bin on the factory partition and sets it through BlueZ's management interface."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"
SRC_URI = "file://swift-bt-addr file://swift-bt-addr.service"
S = "${UNPACKDIR}"
PACKAGE_ARCH = "${MACHINE_ARCH}"
COMPATIBLE_MACHINE = "swift"

inherit systemd

do_install() {
    install -D -m 0755 ${S}/swift-bt-addr ${D}${sbindir}/swift-bt-addr
    install -D -m 0644 ${S}/swift-bt-addr.service ${D}${systemd_system_unitdir}/swift-bt-addr.service
}

RDEPENDS:${PN} = "bluez5"
SYSTEMD_SERVICE:${PN} = "swift-bt-addr.service"
SYSTEMD_AUTO_ENABLE:${PN} = "enable"
