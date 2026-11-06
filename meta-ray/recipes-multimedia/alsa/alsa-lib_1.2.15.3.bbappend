FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"

# Revalidated for this source version; keep the fallback Firefish-only.
SRC_URI:append:firefish = " file://0001-pcm-hw-fallback-to-legacy-time32-ioctls.patch"
PACKAGE_ARCH:firefish = "${MACHINE_ARCH}"
