SUMMARY = "TicWatch Pro 5 (dace) flashable boot artifacts: boot.img, vendor_kernel_boot.img, init_boot.img"
DESCRIPTION = "\
Builds the three .img files dace's bootloader expects, end-to-end from \
bitbake-built inputs: \
\
 - boot.img            = our linux-dace kernel Image, empty ramdisk, \
                         mkbootimg header v4 \
 - vendor_kernel_boot  = ramdisk (kernel modules per dace-vkb-modules.lst, \
                         KMI-CRC-gated against this kernel) + the two dace \
                         DTBs with the Monaco IDP V1.0 overlay and the \
                         dace fixups, mkbootimg header v4, base 0 \
 - init_boot.img       = initramfs-android-image's cpio.gz, repacked as \
                         lz4, mkbootimg header v4 \
\
The module list and the ramdisk assembler are shared with the rest of the \
SW5100 family (sw5100-boot-images.inc); everything that is dace-specific is \
declared here: which DTBs the ABL needs, the variant overlay, the fixups, the \
mkbootimg geometry, the vendor cmdline and the compressor of each ramdisk."

require recipes-bsp/sw5100-boot-images/sw5100-boot-images.inc

# The T5 ABL picks its DTB by msm-id/board-id from the vendor_boot DTB blob and
# falls to EDL without a match, so the base DTBs, the variant overlay and the
# bootconfig are shipped as static inputs.
FILESEXTRAPATHS:prepend:dace := "${THISDIR}/files:"

SRC_URI += "\
    file://dace-vkb-modules.lst \
    file://static/modules.alias \
    file://static/modules.softdep \
    file://static/modules.load.charger \
    file://static/modules.dep \
    file://static/bootconfig \
    file://static/monaco-real.dtb \
    file://static/monacop.dtb \
    file://static/monaco-idp-v1-overlay.dtbo \
"
COMPATIBLE_MACHINE = "dace"

SW5100_VKB_MODULES = "dace-vkb-modules.lst"

# ─── The DTBs the T5 ABL needs ──────────────────────────────────────────────
# monaco-real (qcom,monaco, msm-id 486) + monacop (qcom,monacop, msm-id 517),
# concatenated in this order: the watch is monacop and the ABL selects by
# msm-id. vkb-base.dtb (the aurora one) is NOT used: the ABL rejects it
# (EDL 05c6:900e). Both DTBs already carry ramoops@9ff00000 and the splash
# region, so no node is injected here (SW5100_VKB_INJECT_NODES = 0).
SW5100_VKB_BASE_DTBS = "static/monaco-real.dtb static/monacop.dtb"
SW5100_VKB_INJECT_NODES = "0"

# ─── Variant overlay (Monaco IDP V1.0, board 0x10022) ───────────────────────
# The ABL applies per-board overlays, but this one is not applied on the
# watch (verified live: the touch node never receives the 'panel' property the
# overlay adds, and the vendor driver uses it to power the chip on). Applied
# by hand with fdtoverlay.
SW5100_VKB_OVERLAY = "static/monaco-idp-v1-overlay.dtbo"

# ─── Continuous-splash framebuffer ──────────────────────────────────────────
# The bootloader paints the logo in splash_region@0x5c000000 and SDE keeps
# scanning it until the composer starts. qcom-cont-splash-fb exposes it as
# /dev/fb0 (CONFIG_FB_QCOM_CONT_SPLASH=y) but only if the node exists; the
# stock dace DTBs do not carry it.
SW5100_VKB_INJECT_SPLASH = "1"
SW5100_SPLASH_BASE = "0x5c000000"
SW5100_SPLASH_FRAME = "0x100000"
# Panel: rm69090-amoled-178-cmd, 466x466.
SW5100_SPLASH_WIDTH = "466"
SW5100_SPLASH_HEIGHT = "466"

# ─── mkbootimg geometry ─────────────────────────────────────────────────────
# BASE 0: the T5 ABL expects SMALL ABSOLUTE load addresses (kernel 0x8000,
# ramdisk 0x1000000, dtb 0x1f00000, tags 0x100), NOT base+offset
# (0x10000000+0x8000 = 0x10008000). With base != 0 the vendor_boot is
# rejected (EDL 05c6:900e / static logo).
MKBOOTIMG_BASE = "0x0"

# The stock vendor cmdline the watch has always booted with. It carries
# androidboot.hardware=dace (the bootconfig file adds androidboot.memcg=1) and
# the vfb geometry psplash/cont-splash use.
SW5100_VENDOR_CMDLINE = "lpm_levels.sleep_disabled=1 video=vfb:640x400,bpp=32,memsize=3072000 msm_rtb.filter=0x237 service_locator.enable=1 swiotlb=noforce kpti=off cgroup.memory=nokmem,nosocket loop.max_part=7 bootconfig qcom_geni_serial.con_enabled=0 androidboot.hardware=dace bootconfig buildvariant=user fw_devlink=permissive"
SW5100_VKB_BOOTCONFIG = "static/bootconfig"

# ─── Ramdisk compressors ────────────────────────────────────────────────────
# Empirically pinned to what the watch boots with: the vendor ramdisk goes
# gzip (the kernel decompresses it: CONFIG_RD_GZIP=y, CONFIG_RD_LZ4 is NOT
# set) and the init_boot ramdisk goes lz4 (the bootloader hands it over the
# same way the stock/asteroid chain has always done).
SW5100_VKB_RD_COMPRESS = "gzip"
SW5100_INIT_RD_COMPRESS = "lz4"

# ─── Kernel artifact paths ───
# linux-dace builds out-of-tree: source in STAGING_KERNEL_DIR,
# .config/Image/Module.symvers in STAGING_KERNEL_BUILDDIR. .ko's install into
# the recipe's package/ via kernel.bbclass.
require recipes-kernel/linux/linux-dace-version.inc
# The kernel keeps the Mobvoi EXTRAVERSION, so its /lib/modules directory
# carries the suffixed release, not the bare version: KMODVER is the name
# linux-dace-modules installs its .ko's under and linux-dace its kernel .ko's.
DACE_KREL ?= "${DACE_KERNEL_VERSION}-g7f9d6c16b5cd-ab151"
KMODVER ?= "${DACE_KREL}"
# ${BP} of linux-dace is the bare version + "+git" (its PV).
LINUX_DACE_WORKDIR ?= "${TMPDIR}/work/${MACHINE}${TARGET_VENDOR}-${TARGET_OS}/linux-dace/${DACE_KERNEL_VERSION}+git"
SW5100_KERNEL_PKGDIR ?= "${LINUX_DACE_WORKDIR}/package/usr/lib/modules/${DACE_KREL}/kernel"
SW5100_KERNEL_IMAGE ?= "${LINUX_DACE_WORKDIR}/build/arch/arm64/boot/Image"
SW5100_KERNEL_SYMVERS ?= "${LINUX_DACE_WORKDIR}/build/Module.symvers"

SW5100_VKB_DTB_EDIT = "dace_vkb_edit_dtb"
SW5100_VKB_DTB_EDIT_POST = "dace_vkb_edit_dtb_post"

# Per-DTB fixups: each one corrects a property the stock DT carries in a shape
# this kernel's drivers do not read (details at each block). The driver-side
# halves live in linux-dace/linux-dace-modules. $1 = DTB being assembled.
dace_vkb_edit_dtb() {
    DTB="$1"
    FDTPUT=${STAGING_BINDIR_NATIVE}/fdtput
    FDTGET=${STAGING_BINDIR_NATIVE}/fdtget

    # ── USB: dr_mode=peripheral ─────────────────────────────────────────────
    # With "otg" the core waits for the glue's role decision (extcon/io-channels
    # of the charger); without charger/EUD there is no cable -> the dwc3 never
    # goes out to the bus and the host does not enumerate. peripheral = direct
    # gadget, without waiting for extcon.
    "$FDTPUT" -t s "$DTB" /soc/hsusb@4e00000/dwc3@4e00000 dr_mode peripheral

    # ── eMMC (sdhc_1) ──────────────────────────────────────────────────────
    # In the stock DT it comes disabled (Wear OS enables it via the board dtbo
    # overlays, which our boot does not apply). Supplies: pm5100_l25 (3.08V,
    # phandle 0x132) and pm5100_l15 (1.8V io, 0x182).
    # Without the OPP table: it requires ICC paths (required-opps) and without
    # qnoc they are empty -> _opp_add_static_v2 fails (-22) and the probe
    # aborts. Without OPP the sdhci runs with the fixed ABL clocks.
    "$FDTPUT" -t s "$DTB" /soc/sdhci@4744000 status ok
    "$FDTPUT" -t x "$DTB" /soc/sdhci@4744000 vdd-supply 0x132
    "$FDTPUT" -t x "$DTB" /soc/sdhci@4744000 vdd-io-supply 0x182
    "$FDTPUT" -d "$DTB" /soc/sdhci@4744000 operating-points-v2

    # ── Touch (Zinitix BT541 on i2c-1 @0x20) ───────────────────────────────
    # The node describes the panel with Mobvoi's own contract: compatible
    # "zinitix,zinitix-ts", zinitix,reset-gpio (tlmm 12, ACTIVE_LOW),
    # zinitix,x_resolution (0x1d1) and the three rails vdd (0x84), vdd-v1
    # (0x83) and vcc_i2c (0x85). The fixups add the generic bindings on top
    # and keep the original values in place: "zinitix,bt541" goes second (the
    # first compatible is what this device ships and what other drivers match
    # on), vddo is the I/O rail (= vcc_i2c), and size-x/y carry the resolution
    # for touchscreen_parse_properties(). reset-gpios is spelled with the tlmm
    # phandle read from the DTB, not a hardcoded one.
    Z=/soc/qcom,qupv3_0_geni_se@4ac0000/i2c@4a84000/zinitix_ts@20
    TLMM=$("$FDTGET" -t x "$DTB" /soc/pinctrl@500000 phandle)
    "$FDTPUT" -t s "$DTB" $Z compatible "zinitix,zinitix-ts" "zinitix,bt541"
    "$FDTPUT" -t x "$DTB" $Z vddo-supply 0x85
    "$FDTPUT" -t x "$DTB" $Z touchscreen-size-x 0x1d1
    "$FDTPUT" -t x "$DTB" $Z touchscreen-size-y 0x1d1
    "$FDTPUT" -t x "$DTB" $Z reset-gpios "$TLMM" 0x0c 1

    # ── BT (WCN3988 behind the slate MCU) ──────────────────────────────────
    # The HAL derives the SOC from the FIRST compatible: qcc5100 -> slate
    # (wcn3990 first would pick cherokee, the AP UART path, and the chip stays
    # mute). The kernel drivers match any compatible, so wcn3990 is kept
    # second for their tables. With soc=slate the HAL does not vote
    # regulators, so btpower needs the four rails spelled out: io L17A
    # (0x184), core/RFA L13A (0x181), PA/CH0 L26A (0x84), XO L14A (0x131).
    # bt-sw-ctrl-gpio ships commented out in the stock DTSI and the HAL asks
    # BT_CMD_CHECK_SW_CTRL: added as tlmm 69, ACTIVE_HIGH (with the tlmm
    # phandle read above).
    BT=/soc/bt_wcn3990
    "$FDTPUT" -t s "$DTB" $BT compatible "qcom,qcc5100" "qcom,wcn3990"
    "$FDTPUT" -t x "$DTB" $BT qcom,bt-vdd-io-supply 0x184
    "$FDTPUT" -t x "$DTB" $BT qcom,bt-vdd-core-supply 0x181
    "$FDTPUT" -t x "$DTB" $BT qcom,bt-vdd-pa-supply 0x84
    "$FDTPUT" -t x "$DTB" $BT qcom,bt-vdd-xtal-supply 0x131
    "$FDTPUT" -t x "$DTB" $BT qcom,bt-sw-ctrl-gpio "$TLMM" 69 0

    bbnote "dace: pre-overlay fixups applied to $(basename "$DTB") (dr_mode, sdhc_1, touch, BT)"
}

# Post-overlay fixups: the icnss node only exists once monaco-idp-v1-overlay.dtbo
# has been merged (it lives in fragment@18 of the overlay), so it cannot be
# edited from dace_vkb_edit_dtb().
dace_vkb_edit_dtb_post() {
    DTB="$1"
    FDTPUT=${STAGING_BINDIR_NATIVE}/fdtput
    FDTGET=${STAGING_BINDIR_NATIVE}/fdtget

    # ── BT: keep the HS UART muxed to qup05 in every power state ───────────
    # The WCN3988 sits on qup05 (gpio26-29: TX/RX/CTS/RTS) and the DT declares
    # four pinctrl states for qcom,qup_uart@4a94000, but only "active" selects
    # the qup05 function: "default", "sleep" and "shutdown" map those pins to
    # plain GPIO. msm_geni_serial does select them (power_off() on runtime
    # suspend, shutdown() when the port is closed), so the chip ends up
    # disconnected from the UART block: it never answers the firmware download
    # and the vendor HAL reports a chip it cannot identify. Point every state
    # at the pin groups of "active"; the phandles are read back from pinctrl-1
    # so the fixup does not depend on the DT's phandle numbering.
    UART=/soc/qcom,qupv3_0_geni_se@4ac0000/qcom,qup_uart@4a94000
    ACT=$("$FDTGET" -t x "$DTB" $UART pinctrl-1)
    for p in pinctrl-0 pinctrl-2 pinctrl-3; do
        "$FDTPUT" -t x "$DTB" $UART $p $ACT
    done

    # ── WLAN: make dace's icnss look like aurora's ─────────────────────────
    # On dace the WLAN RF lives in the slate MCU (qcom,is_slate_rfa), on aurora
    # in the modem (rf_subtype=1). Deleting the bool (setting it to 0 does not
    # work: of_property_read_bool only checks presence) and asking for the
    # APACHE RF keeps icnss2 from blocking on the slatefw SSR.
    "$FDTPUT" -d "$DTB" /soc/qcom,icnss@C800000 qcom,is_slate_rfa
    "$FDTPUT" -t x "$DTB" /soc/qcom,icnss@C800000 qcom,rf_subtype 1

    bbnote "dace: post-overlay fixups applied to $(basename "$DTB") (bt-uart, icnss)"
}
