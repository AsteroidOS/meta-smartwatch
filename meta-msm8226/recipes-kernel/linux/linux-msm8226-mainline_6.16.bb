require recipes-kernel/linux/linux-yocto.inc

SECTION = "kernel"
SUMMARY = "Mainline-based kernel for Qualcomm MSM8226/APQ8026 smartwatches"
DESCRIPTION = "Luca Weiss' msm8226-mainline tree (6.16) plus AsteroidOS panel \
drivers and device trees. Shared by every <device>-mainline machine."
HOMEPAGE = "https://github.com/z3ntu/linux"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=6bc538ed5bd9a7fc9398086aedcd7e46"
COMPATIBLE_MACHINE = "msm8226-mainline"

KCONFIG_MODE = "alldefconfig"

DEPENDS += "rsync-native"

SRC_URI = "git://github.com/z3ntu/linux;branch=qcom-msm8226-6.16.y-tmp;protocol=https \
    file://0001-drm-panel-Add-the-ASUS-ZenWatch-2-WI501Q-sparrow-pan.patch \
    file://0002-ARM-dts-qcom-apq8026-asus-sparrow-Enable-display-GPU.patch \
    file://0003-drm-msm-mdss-restore-the-MDSS-secure-config-on-mdp5-.patch \
    file://0004-drm-msm-mdp5-run-the-TE-less-tearcheck-at-the-panel-.patch \
    file://0005-drm-msm-dsi-wait-for-the-cmd-mode-MDP-stream-before-.patch \
    file://0006-drm-msm-never-purge-VRAM-carveout-objects.patch \
    file://0007-drm-msm-use-a-64-bit-division-for-the-GPU-clock-esti.patch \
    file://0008-drm-msm-mdp5-give-each-pipe-three-SMP-blocks-like-do.patch \
    file://0009-drm-msm-dsi-log-FIFO-errors-and-reset-the-host-after.patch \
    file://0010-drm-msm-serialise-DSI-command-DMAs-against-command-m.patch \
    file://0011-pinctrl-qcom-msm8226-add-the-mdp_vsync-function-on-g.patch \
    file://0012-drm-msm-mdp5-add-a-tearcheck_height-module-parameter.patch \
    file://0013-ARM-dts-qcom-apq8026-asus-sparrow-route-the-panel-TE.patch \
    file://0014-drm-panel-asus-sparrow-rm69032-link-rate-brightness-.patch \
    file://0015-drm-msm-mdp5-drop-stale-hwpipe-references-left-behin.patch \
    file://0016-Input-it7260-use-a-level-triggered-interrupt-on-the-.patch \
    file://0017-Input-it7260-leave-the-tap-only-low-power-mode-on-re.patch \
    file://0018-Input-it7260-reset-the-controller-to-leave-low-power.patch \
    file://0019-ARM-dts-qcom-apq8026-asus-sparrow-Describe-the-IT726.patch \
    file://0020-Input-it7260-enable-the-controller-s-supplies.patch \
    file://0021-ARM-dts-qcom-apq8026-asus-sparrow-Describe-the-IT726.patch \
    file://0022-ARM-dts-qcom-apq8026-asus-sparrow-use-in-band-SDIO-i.patch \
    file://0023-ARM-dts-qcom-apq8026-asus-sparrow-keep-the-WLAN-SDIO.patch \
    file://0024-ARM-dts-qcom-apq8026-asus-sparrow-Reserve-a-ramoops-.patch \
    file://0025-Input-pm8941-pwrkey-pre-arm-the-warm-reset-at-probe-.patch \
    file://0026-power-reset-qcom-pon-log-the-power-on-and-reset-reas.patch \
    file://0027-ARM-dts-qcom-apq8026-asus-sparrow-voltage-based-batt.patch \
    file://0028-iio-adc-qcom-spmi-vadc-scale-the-VBAT_SNS-channel-li.patch \
    file://0029-power-supply-generic-adc-battery-report-a-capacity-f.patch \
    file://0030-power-supply-generic-adc-battery-cope-with-ADCs-that.patch \
    file://0031-power-supply-generic-adc-battery-Prefer-the-charger-.patch \
    file://0032-iio-adc-qcom-spmi-iadc-fix-the-sign-and-the-unit-of-.patch \
    file://0033-ARM-dts-qcom-apq8026-asus-sparrow-Expose-the-battery.patch \
    file://0034-iio-imu-Add-a-driver-for-the-PNI-SENtral-EM7180-EM71.patch \
    file://0035-ARM-dts-qcom-apq8026-asus-sparrow-Add-the-EM7184-sen.patch \
    file://defconfig \
"
SRCREV = "c25e1f61d37c81128319f8c2a3321332cac2aa85"

# z3ntu/linux carries hundreds of branches (a full mirror is >10 GB); fetch
# only the pinned revision. Bitbake does a direct depth-1 fetch from the
# server when no full clone exists yet.
BB_GIT_SHALLOW = "1"
BB_GIT_SHALLOW_DEPTH = "1"
BB_GENERATE_SHALLOW_TARBALLS = "1"
LINUX_VERSION ?= "6.16.12"
LINUX_VERSION_EXTENSION = ""
PE = "1"
PV = "${LINUX_VERSION}+git${SRCPV}"

do_configure:prepend() {
    install -m 644 -D ${UNPACKDIR}/defconfig ${WORKDIR}/defconfig
}

# The LK bootloader of these watches boots a zImage with the device tree(s)
# appended (CONFIG_ARM_APPENDED_DTB); mkbootimg packs that concatenation. A
# machine may list several DTBs (one per case size), LK picks by msm-id.
KERNEL_OUTPUT = "${KERNEL_OUTPUT_DIR}/${KERNEL_IMAGETYPE}-dtb"
do_deploy:prepend() {
    cp ${KERNEL_OUTPUT_DIR}/${KERNEL_IMAGETYPE} ${KERNEL_OUTPUT}
    for dtb in ${KERNEL_DEVICETREE}; do
        cat ${KERNEL_OUTPUT_DIR}/dts/${dtb} >> ${KERNEL_OUTPUT}
    done
}

inherit mkbootimg
