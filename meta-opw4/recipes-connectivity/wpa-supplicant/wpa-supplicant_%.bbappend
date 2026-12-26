FILESEXTRAPATHS:prepend:opw4 := "${THISDIR}/${PN}:"
SRC_URI:append:opw4 = " file://0001-config-Do-not-offload-scans-to-the-driver-by-default.patch"
PACKAGE_ARCH:opw4 = "${MACHINE_ARCH}"
