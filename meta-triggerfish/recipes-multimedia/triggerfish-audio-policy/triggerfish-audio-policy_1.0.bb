SUMMARY = "triggerfish: derive PulseAudio's droid audio policy configuration"
DESCRIPTION = "The vendor audio policy configuration includes a file the vendor \
image does not ship, so module-droid-card cannot parse it. This copies it at \
boot without that include."

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

COMPATIBLE_MACHINE = "triggerfish"
PACKAGE_ARCH = "${MACHINE_ARCH}"

SRC_URI = "file://triggerfish-audio-policy.sh \
           file://triggerfish-audio-policy.service"

S = "${UNPACKDIR}"

inherit systemd

do_install() {
    install -d ${D}${libexecdir}
    install -m 0755 ${UNPACKDIR}/triggerfish-audio-policy.sh ${D}${libexecdir}/triggerfish-audio-policy.sh
    install -d ${D}${systemd_unitdir}/system
    install -m 0644 ${UNPACKDIR}/triggerfish-audio-policy.service ${D}${systemd_unitdir}/system/triggerfish-audio-policy.service
}

FILES:${PN} = "${libexecdir}/triggerfish-audio-policy.sh \
               ${systemd_unitdir}/system/triggerfish-audio-policy.service"

SYSTEMD_SERVICE:${PN} = "triggerfish-audio-policy.service"
SYSTEMD_AUTO_ENABLE:${PN} = "enable"
