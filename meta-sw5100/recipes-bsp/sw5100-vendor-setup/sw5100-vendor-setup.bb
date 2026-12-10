SUMMARY = "Vendor-image dependent setup"
DESCRIPTION = "Once the vendor partition is mounted, re-probes the devices \
in SW5100_FIRMWARE_REPROBE whose drivers failed for lack of their firmware."

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

COMPATIBLE_MACHINE = "sw5100"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit systemd

SRC_URI = "file://sw5100-vendor-setup.sh \
           file://sw5100-vendor-setup.service"
S = "${UNPACKDIR}"

# "bus:driver:device" entries. Set in the machine configuration.
SW5100_FIRMWARE_REPROBE ?= "i2c:cs40l26:0-0043"

do_install() {
    install -d ${D}${libexecdir} ${D}${systemd_system_unitdir} ${D}${sysconfdir}/default
    install -m 0755 ${UNPACKDIR}/sw5100-vendor-setup.sh ${D}${libexecdir}/sw5100-vendor-setup
    install -m 0644 ${UNPACKDIR}/sw5100-vendor-setup.service ${D}${systemd_system_unitdir}/
    printf 'SW5100_FIRMWARE_REPROBE="%s"\n' "${SW5100_FIRMWARE_REPROBE}" \
        > ${D}${sysconfdir}/default/sw5100-vendor-setup
    chmod 0644 ${D}${sysconfdir}/default/sw5100-vendor-setup
}

SYSTEMD_SERVICE:${PN} = "sw5100-vendor-setup.service"
FILES:${PN} = "${libexecdir} ${systemd_system_unitdir} ${sysconfdir}/default"
