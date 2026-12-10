SUMMARY = "Map the Android logical partitions inside super"
DESCRIPTION = "Creates dm-linear devices for one slot's logical partitions \
from super's LP metadata, plus the /vendor and /system links. fstab (from \
the base-files bbappend) mounts them under /android."

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

COMPATIBLE_MACHINE = "sw5100"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit systemd

SRC_URI = "file://sw5100-dm-super.sh \
           file://sw5100-dm-super.service"
S = "${UNPACKDIR}"

# Set in the machine configuration (SW5100_ANDROID_PARTITIONS and
# SW5100_SLOT_PARTITIONS: see sw5100.inc):
#  SW5100_SUPER_SLOT          booted (androidboot.slot_suffix), a, b, or
#                             empty for a device without slots
#  SW5100_HYBRIS_SYSTEM_DIR   what /system points to, relative to /
SW5100_SUPER_SLOT ?= "booted"
SW5100_HYBRIS_SYSTEM_DIR ?= "var/lib/lxc/android/rootfs/system"

RDEPENDS:${PN} = "lvm2 libdevmapper"

do_install() {
    install -d ${D}${libexecdir} ${D}${systemd_system_unitdir} ${D}${sysconfdir}/default
    install -m 0755 ${UNPACKDIR}/sw5100-dm-super.sh ${D}${libexecdir}/sw5100-dm-super
    install -m 0644 ${UNPACKDIR}/sw5100-dm-super.service ${D}${systemd_system_unitdir}/sw5100-dm-super.service
    printf '%s="%s"\n' \
        SW5100_SUPER_SLOT "${SW5100_SUPER_SLOT}" \
        SW5100_SLOT_PARTITIONS "${SW5100_SLOT_PARTITIONS}" \
        > ${D}${sysconfdir}/default/sw5100-dm-super
    chmod 0644 ${D}${sysconfdir}/default/sw5100-dm-super

    for p in ${SW5100_ANDROID_PARTITIONS}; do
        install -d ${D}/android/$p
    done
    ln -s android/vendor ${D}/vendor
    ln -s ${SW5100_HYBRIS_SYSTEM_DIR} ${D}/system
}

SYSTEMD_SERVICE:${PN} = "sw5100-dm-super.service"
FILES:${PN} = "${libexecdir} ${systemd_system_unitdir} ${sysconfdir}/default \
               /android /vendor /system"
