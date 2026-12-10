SUMMARY = "udev rule that keeps eMMC partition probing off the boot path"
DESCRIPTION = "Gives the eMMC partitions that the host does not mount only \
their by-partlabel link and skips the generic persistent-storage probing \
for them, so the root partition's device unit shows up sooner."

LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-3.0-only;md5=c79ff39f19dfec6d293b95dea7b07891"

COMPATIBLE_MACHINE = "sw5100"
PACKAGE_ARCH = "${MACHINE_ARCH}"

SRC_URI = "file://59-sw5100-partitions.rules"
S = "${UNPACKDIR}"

do_install() {
    install -d ${D}${sysconfdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/59-sw5100-partitions.rules \
        ${D}${sysconfdir}/udev/rules.d/59-sw5100-partitions.rules
}

FILES:${PN} = "${sysconfdir}/udev/rules.d/59-sw5100-partitions.rules"
