SUMMARY = "Lets the GPS HAL in the user's session reach /dev/gps and mnld"
DESCRIPTION = "mnld creates its socket with Android's inet group (3003). This \
adds the user to an inet group with that ID and opens /dev/gps to the gps group."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"
SRC_URI = "file://60-mtk-gps.rules"
S = "${UNPACKDIR}"
COMPATIBLE_MACHINE = "pike"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit asteroid-users

GROUPADD_PARAM:${PN}:append = "; -g 3003 inet"
GROUPMEMS_PARAM:${PN} = "-a ceres -g inet"

do_install() {
    install -d ${D}${sysconfdir}/udev/rules.d
    install -m 0644 60-mtk-gps.rules ${D}${sysconfdir}/udev/rules.d/
}

FILES:${PN} = "${sysconfdir}/udev"
