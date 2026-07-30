FILESEXTRAPATHS:prepend:medaka := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:medaka = "medaka"

# 32bit busybox interacts with the 64bit kernel in a way that makes loop mounts
# fail, so pull in util-linux-mount which works. The bootloader doesn't always
# recreate the userdata FS, so ship e2fsprogs to let the user fix it.
RDEPENDS:${PN}:append:medaka = " util-linux-mount e2fsprogs"
