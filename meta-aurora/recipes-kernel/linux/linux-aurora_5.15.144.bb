require recipes-kernel/linux/linux-sw5100.inc

SUMMARY = "Pixel Watch 2 (aurora) kernel — UBPorts/Halium google-eos 5.15"
HOMEPAGE = "https://gitlab.com/ubports/porting/community-ports/android13/google-eos"
COMPATIBLE_MACHINE = "aurora"

# Pixel Watch 2 (aurora) kernel: the UBPorts/Halium kernel-for-google-eos tree,
# built from source in Yocto. linux-sw5100.inc generates the .config
# (merge_config of gki_defconfig + monaco_GKI.config + sw5100-common.fragment
# + sw5100.fragment).
SRC_URI = "git://gitlab.com/ubports/porting/community-ports/android13/google-eos/kernel-for-google-eos.git;branch=halium-13.0;protocol=https \
           file://sw5100.fragment \
           ${SW5100_KERNEL_PATCHES} \
           file://smblite-rerun-apsd-on-float.patch \
           ${SW5100_KERNEL_PATCHES_LATE}"
SRCREV = "063840c5aae117bf0faac8b34fba0e37c9f619f8"
require linux-aurora-version.inc
LINUX_VERSION = "${AURORA_KERNEL_VERSION}"
PV = "${AURORA_KERNEL_VERSION}+git${SRCPV}"

# systemd.log_target=kmsg routes userspace logs to the kernel console so every
# channel also captures the userspace boot; info level is one line per unit
# (enough to locate a stall). console=ttyGS0,115200 routes kernel printk to the
# USB-gadget CDC-ACM serial that g_serial (CONFIG_USB_G_SERIAL=y) registers on
# the dwc3 UDC once the full USB supplier chain (extcon-usb-shim -> dwc3-msm +
# phy-msm-ssusb-qmp -> udc-core) binds, mid-boot. ttyGS0 doesn't exist until
# then; pre-bind printk is buffered in the kernel ring and replayed when the
# console attaches. Being the LAST console= entry makes it /dev/console for
# userspace, so systemd (which has systemd.log_target=kmsg above) and any other
# /dev/console writer also lands on the host's /dev/cu.usbmodem*. tty0 stays as
# the fallback VT console (CONFIG_VT block in sw5100.fragment). Baud rate is
# ignored by the USB transport but the kernel's console framework parses the
# field, so a value must be given.
# Production cmdline. systempart/datapart are explicit in case the bootloader
# omits them on some slot. console=tty0 keeps the VT console (CONFIG_VT in
# sw5100.fragment); apparmor is the active LSM so no selinux args.
SW5100_KERNEL_CMDLINE = "systempart=/dev/mapper/system datapart=/dev/mmcblk0p82 console=tty0"
