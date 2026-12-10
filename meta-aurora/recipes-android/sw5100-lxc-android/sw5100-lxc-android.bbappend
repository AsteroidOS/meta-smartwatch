# The rootfs mount and the container order themselves after
# aurora-vendor-mount.service, which maps and mounts /android/vendor.
RDEPENDS:${PN}:append:aurora = " aurora-vendor-mount"
