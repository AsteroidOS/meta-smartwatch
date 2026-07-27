require recipes-kernel/linux/linux-yocto.inc
inherit gettext

SECTION = "kernel"
SUMMARY = "Android kernel for the LG Watch Urbane 2nd edition"
HOMEPAGE = "https://android.googlesource.com/"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=d7810fab7487fb0aad327b76f1be7cd7"
COMPATIBLE_MACHINE = "nemo"

KCONFIG_MODE = "alldefconfig"

EXTRA_OEMAKE:append = " \
    KCFLAGS+=' -std=gnu17' \
    HOSTCFLAGS+=' -std=gnu17' \
"

SRC_URI = "git://android.googlesource.com/kernel/msm;branch=android-msm-nemo-3.10-n-preview-4-wear-release;protocol=https \
    file://0001-scripts-dtc-Remove-redundant-YYLOC-global-declaratio.patch \
    file://0002-static-inline-in-ARM-ftrace.h.patch;striplevel=1 \
    file://0003-Backport-mainline-4.1-Bluetooth-subsystem.patch;striplevel=1 \
    file://0006-ARM-uaccess-remove-put_user-code-duplication.patch \
    file://0007-random-introduce-getrandom-2-system-call.patch \
    file://0008-ARM-wire-up-getrandom-syscall.patch \
    file://0009-ARM-8933-1-replace-Sun-Solaris-style-flag-on-section.patch \
    file://0010-vfs-allow-umount-to-handle-mountpoints-without-reval.patch \
    file://0012-nemo-dts-fix-cont-splash-memblock-reserve.patch \
    file://defconfig "
SRCREV = "3dfd484b0b21fbf4c10fc775cd88e0cfebd4e93a"
LINUX_VERSION ?= "3.10.40"
LINUX_VERSION_EXTENSION = ""
PE = "1"
PV = "${LINUX_VERSION}+git${SRCPV}"

# symbol_why.py cannot analyse this vendor tree: kconfiglib chokes on
# drivers/media/usb/stk1160/Kconfig:20 ("couldn't parse '.'").
do_kernel_configcheck() {
    :
}

do_configure:prepend() {
    install -m 644 -D ${UNPACKDIR}/defconfig ${WORKDIR}/defconfig
}

do_install:append() {
    rm -rf ${D}/usr/src/usr/
}

MKBOOTIMG_CMDLINE = "androidboot.hardware=nemo user_debug=31 maxcpus=4 msm_rtb.filter=0x3F pm_levels.sleep_disabled=1 selinux=0 SYSTEMD_CGROUP_ENABLE_LEGACY_FORCE=1"
MKBOOTIMG_BOARD = "nemo"
MKBOOTIMG_ARGS = "--base 0x00000000 --kernel_offset 0x00008000 --ramdisk_offset 0x08500000 --tags_offset 0x01900000 --pagesize 2048"

inherit mkbootimg old-kernel-gcc-hdrs
