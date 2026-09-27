require recipes-kernel/linux/linux-sw5100.inc

SUMMARY = "TicWatch Pro 5 (dace) kernel — UBPorts/Halium google-eos 5.15"
HOMEPAGE = "https://gitlab.com/ubports/porting/community-ports/android13/google-eos"
COMPATIBLE_MACHINE = "dace"

# TicWatch Pro 5 (dace) kernel: the UBPorts/Halium kernel-for-google-eos tree,
# built from source in Yocto. linux-sw5100.inc generates the .config
# (merge_config of gki_defconfig + monaco_GKI.config + sw5100-common.fragment
# + sw5100.fragment).
SRC_URI = "git://gitlab.com/ubports/porting/community-ports/android13/google-eos/kernel-for-google-eos.git;branch=halium-13.0;protocol=https \
           file://sw5100.fragment \
           file://dace-slatecom-ssr.py \
           ${SW5100_KERNEL_PATCHES} \
           file://dwc3-msm-skip-deferred-extcon.patch \
           file://dwc3-msm-force-vbus-peripheral.patch \
           file://dace-dwc3-extcon-retry.patch \
           file://dace-dwc3-vbus-peripheral-sm.patch \
           file://dace-stock-stubs.patch \
           file://dace-module-cfi-abi-slot.patch \
           file://dace-power-state-stock-abi.patch \
           file://opp-icc-tolerant.patch \
           file://dace-iommu-defer.patch \
           file://arm-smmu-skip-init.patch \
           file://dace-hs-uart-pinctrl.patch \
           file://wcn3988-bt.patch \
           file://phy-msm-snps-hs-eud-tolerant.patch \
           ${SW5100_KERNEL_PATCHES_LATE}"
SRCREV = "063840c5aae117bf0faac8b34fba0e37c9f619f8"
require linux-dace-version.inc
LINUX_VERSION = "${DACE_KERNEL_VERSION}"
PV = "${DACE_KERNEL_VERSION}+git${SRCPV}"

# Keep the localversion of the Mobvoi vendor build
# (5.15.144-g7f9d6c16b5cd-ab151): every module this tree builds reports it, so
# /lib/modules paths stay stable and any binary built against that kernel
# (vendor modules kept outside this layer) still matches its vermagic.
EXTRA_OEMAKE:append = " EXTRAVERSION=-g7f9d6c16b5cd-ab151"

# The slate SSR registers its notifier with IS_BUILTIN(), but QCOM_RPROC_COMMON
# is =m here, so the MCU never received its SPI_FREE. Fixed in the source by a
# do_patch postfunc, which runs after the patches and before do_configure
# merges the .config. It has to be a postfunc: do_patch is python
# (patch.bbclass exports `python patch_do_patch()`), so a shell
# `do_patch:append()` body is merged into that python function and fails to
# parse.
#
# The name must not contain dashes: bb.parse accepts them in a shell function
# definition, but bb.data.emit_var() refuses to write any variable whose name
# has a '-' into the run script, so the body is dropped silently and only the
# invocation line survives ("dace-slatecom-ssr: not found", exit 127).
do_patch[postfuncs] += "dace_slatecom_ssr"

dace_slatecom_ssr() {
    python3 ${UNPACKDIR}/dace-slatecom-ssr.py \
        ${S}/drivers/soc/qcom/slatecom_interface.c 2>/dev/null || true
}

# datapart is the T5 userdata partition (p62). console=ttyGS0,115200 routes
# printk to the USB-gadget CDC-ACM serial that g_serial registers on the dwc3
# UDC once the USB supplier chain binds; tty0 stays as the fallback VT console.
SW5100_KERNEL_CMDLINE = "systempart=/dev/mapper/system datapart=/dev/mmcblk0p62 console=tty0 console=ttyGS0,115200"
