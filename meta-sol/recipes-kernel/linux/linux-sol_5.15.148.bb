require recipes-kernel/linux/linux-sw5100.inc

SUMMARY = "Pixel Watch 3 (sol) kernel: Google's msm 5.15 (seluna, Android 14 Wear)"
HOMEPAGE = "https://android.googlesource.com/kernel/msm"
COMPATIBLE_MACHINE = "sol"

SRC_URI = "git://android.googlesource.com/kernel/msm;branch=android-msm-seluna-5.15-android14-wear;protocol=https \
           file://sw5100.fragment \
           ${SW5100_KERNEL_PATCHES} \
           file://geni-serial-resume-on-tx.patch \
           file://geni-serial-wakelock-only-on-rx.patch \
           file://geni-serial-force-suspend-like-spi.patch \
           ${SW5100_KERNEL_PATCHES_LATE}"
SRCREV = "6c2216b229e8427961c29bdc5c3bf95088d9615c"
require linux-sol-version.inc
LINUX_VERSION = "${SOL_KERNEL_VERSION}"
PV = "${SOL_KERNEL_VERSION}+git${SRCPV}"

# systempart/datapart are explicit in case the bootloader omits them on a slot.
#
# firmware_class.path: the kernel takes up to ten comma-separated directories
# and searches them before /lib/firmware. /vendor/firmware holds the ADSP, GPU
# and haptics firmware; the modem image follows it. The bootloader appends
# firmware_class.path=/vendor/firmware, which only rewrites the first slot
# with the same value.
#
# lsm=: SELinux instead of AppArmor. Android init calls setexeccon() for every
# service with a seclabel and forks the /vendor subcontext unconditionally.
# Without selinuxfs those fail with EINVAL and no Android service starts.
# CONFIG_LSM lists apparmor first, and the two are exclusive. Nothing here uses
# AppArmor. No policy is loaded: enforcing=0 and androidboot.selinux=permissive
# only let setexeccon succeed.
SW5100_KERNEL_CMDLINE = "systempart=/dev/mapper/system datapart=/dev/mmcblk0p81 console=tty0 firmware_class.path=/vendor/firmware,/vendor/firmware_mnt/image lsm=capability,landlock,lockdown,yama,loadpin,safesetid,integrity,selinux,bpf enforcing=0 androidboot.selinux=permissive"
