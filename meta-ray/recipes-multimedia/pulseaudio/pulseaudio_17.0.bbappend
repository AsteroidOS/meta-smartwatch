FILESEXTRAPATHS:prepend:firefish := "${THISDIR}/${PN}/firefish:"
PACKAGE_ARCH:firefish = "${MACHINE_ARCH}"

# The native source requires its PCM route and supervised stop/crash cleanup.
RDEPENDS:pulseaudio-server:append:firefish = " firefish-audio "
