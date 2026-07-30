FILESEXTRAPATHS:prepend:sturgeon := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:sturgeon = "sturgeon"

SRC_URI:append:sturgeon = " file://init.machine.sh"
