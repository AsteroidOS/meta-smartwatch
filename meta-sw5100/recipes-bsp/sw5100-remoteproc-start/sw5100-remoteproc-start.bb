SUMMARY = "Start the remote processors the Android container needs"
DESCRIPTION = "Starts each remoteproc named in SW5100_START_REMOTEPROCS once \
the modules are loaded and the vendor firmware is mounted, before the \
Android container."

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

COMPATIBLE_MACHINE = "sw5100"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit systemd

SRC_URI = "file://sw5100-remoteproc-start.sh \
           file://sw5100-remoteproc-start.service"
S = "${UNPACKDIR}"

# Ends of /sys/class/remoteproc/*/name, started in order. Set in the machine
# configuration.
SW5100_START_REMOTEPROCS ?= "remoteproc-mss"

do_install() {
    install -d ${D}${libexecdir} ${D}${systemd_system_unitdir} ${D}${sysconfdir}/default
    install -m 0755 ${UNPACKDIR}/sw5100-remoteproc-start.sh ${D}${libexecdir}/sw5100-remoteproc-start
    install -m 0644 ${UNPACKDIR}/sw5100-remoteproc-start.service ${D}${systemd_system_unitdir}/
    printf 'SW5100_START_REMOTEPROCS="%s"\n' "${SW5100_START_REMOTEPROCS}" \
        > ${D}${sysconfdir}/default/sw5100-remoteproc-start
    chmod 0644 ${D}${sysconfdir}/default/sw5100-remoteproc-start
}

SYSTEMD_SERVICE:${PN} = "sw5100-remoteproc-start.service"
FILES:${PN} = "${libexecdir} ${systemd_system_unitdir} ${sysconfdir}/default"
