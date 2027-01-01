#@TYPE: Machine include
#@DESCRIPTION: Common settings for watches on the Snapdragon W5 Gen 1 (SW5100, monaco)

# Recipes and appends in meta-sw5100 act only under this override.
MACHINEOVERRIDES =. "sw5100:"

# The kernel is aarch64; userspace is armv7 for libhybris.
require conf/machine/include/arm/armv7a/tune-cortexa7.inc
DEFAULTTUNE = "armv7vehf-neon"
require conf/machine/include/hybris-watch.inc

# The Android side runs as a Halium LXC container, so drop meta-asteroid's
# `android-init` and meta-android's `android-system` (both added by
# hybris-watch.inc).
# firmwared serves the kernel's user-space firmware loading fallback, which
# this kernel only uses for drivers that ask for it explicitly; the
# firmware these watches need is loaded directly from firmware_class.path,
# and the daemon exits at boot on the venus video codec's request it can't
# satisfy.
IMAGE_INSTALL:remove = "android-init android-system firmwared"

PREFERRED_PROVIDER_virtual/android-system-image = "android"
PREFERRED_VERSION_android = "armv7+pie64"

# The Android base is newer than 11, but the 11 headers are good enough.
PREFERRED_PROVIDER_virtual/android-headers = "android-headers-halium"
PREFERRED_VERSION_android-headers-halium = "11.0"

# Modern kernels use configfs rather than functionfs
PREFERRED_PROVIDER_android-tools-conf = "android-tools-conf-configfs"

# Hardware support packages.
IMAGE_INSTALL += "sensorfw-hybris-binder-plugins udev-droid-system bluebinder swclock-offset asteroid-hrm asteroid-compass"

# Switching Bluetooth on leaves the watch invisible (0x42 Unknown Advertising
# Identifier on power-on, the advertising set is never re-created); re-register
# the advertisement each time.
IMAGE_INSTALL += "bt-adv-rearm"

# The WLAN driver picks the regulatory domain from /lib/firmware/regulatory.db
# at init; without it cfg80211 stays in world-roaming and most channels are
# inactive. wireless-regdb-static ships the upstream database without CRDA.
IMAGE_INSTALL += "wireless-regdb-static"

# Halium-13 LXC container.
IMAGE_INSTALL += "lxc sw5100-lxc-android"

# Keeps eMMC partition probing off the boot path.
IMAGE_INSTALL += "sw5100-partitions"

# Android partitions (sw5100-dm-super, fstab from base-files):
#  SW5100_ANDROID_PARTITIONS  logical partitions mounted under /android; empty
#                             leaves the mounts to the device
#  SW5100_SLOT_PARTITIONS     GPT partitions mapped whole under a slot-free
#                             UUID; modem is mounted at
#                             /android/vendor/firmware_mnt
SW5100_ANDROID_PARTITIONS ?= ""
SW5100_SLOT_PARTITIONS ?= "modem"
