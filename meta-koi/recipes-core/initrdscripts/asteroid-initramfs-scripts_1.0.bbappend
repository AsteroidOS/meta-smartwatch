FILESEXTRAPATHS:prepend:koi := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:koi = "koi"

# The bootloader doesn't always properly recreate the FS on the userdata
# partition. Include e2fsprogs so the user can fix it if they need to.
RDEPENDS:${PN}:append:koi = " e2fsprogs"
