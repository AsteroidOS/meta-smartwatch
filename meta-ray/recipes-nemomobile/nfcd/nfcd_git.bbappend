# Firefish has a verified native adapter; leave other machines unchanged.
PACKAGE_ARCH:firefish = "${MACHINE_ARCH}"
SYSTEMD_AUTO_ENABLE:${PN}:firefish = "enable"
