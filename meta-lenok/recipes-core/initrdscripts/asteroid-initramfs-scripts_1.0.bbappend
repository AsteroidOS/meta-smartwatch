FILESEXTRAPATHS:prepend:lenok := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:lenok = "lenok"

SRC_URI:append:lenok = " file://init.machine.sh"
