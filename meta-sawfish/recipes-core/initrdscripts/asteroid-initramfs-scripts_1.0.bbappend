FILESEXTRAPATHS:prepend:sawfish := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:sawfish = "sawfish"

SRC_URI:append:sawfish = " file://init.machine.sh"
