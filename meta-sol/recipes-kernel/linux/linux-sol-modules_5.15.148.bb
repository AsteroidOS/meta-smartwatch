require recipes-kernel/linux/linux-sw5100-modules.inc

SUMMARY = "Pixel Watch 3 (sol) Qualcomm/Google vendor kernel modules"
DESCRIPTION = "Builds sol's vendor kernel modules (securemsm, nanohub, \
mcu_display, audio, display, graphics, bms, the qcom charger/fuel gauge, \
extcon shim, touch, Broadcom BT and WLAN, mcu_mic_codec, cs40l26 haptics) \
from Google's sources against linux-sol with the same clang and config, so \
vermagic, CRCs and ABI match by construction. Every repo is pinned; the \
branch is android-msm-seluna-5.15-android14-wear unless noted."
COMPATIBLE_MACHINE = "sol"

# OE appends "+<every SRCREV>" to PKGV for multi-SRCREV git recipes, which
# pushed the .ipk filename past NAME_MAX. Pin PKGV; SRCREV_<name> still pins
# every repo and task hashes still track it.
require linux-sol-version.inc
PV = "${SOL_KERNEL_VERSION}"
PKGV = "${SOL_KERNEL_VERSION}"
KREL ?= "${SOL_KERNEL_VERSION}"

# Module repos at the private/ paths build.config.sw5100 and the
# kernel-platform manifest expect.
AGM = "git://android.googlesource.com/kernel"
SRC_URI = "\
  ${AGM}/msm-extra;protocol=https;branch=${KBR};name=audio;destsuffix=src/private/msm-google-modules/audio \
  ${AGM}/msm-extra/display-drivers;protocol=https;branch=${KBR};name=display;destsuffix=src/private/msm-google-modules/display \
  ${AGM}/msm-modules/graphics;protocol=https;branch=${KBR};name=graphics;destsuffix=src/private/msm-google-modules/graphics \
  ${AGM}/msm-modules/securemsm;protocol=https;branch=${KBR};name=securemsm;destsuffix=src/private/msm-google-modules/securemsm \
  ${AGM}/google-modules/soc/msm;protocol=https;branch=${KBR};name=socmsm;destsuffix=src/private/google-modules/soc/msm \
  ${AGM}/google-modules/bms;protocol=https;branch=${KBR};name=bms;destsuffix=src/private/google-modules/bms \
  ${AGM}/google-modules/touch/novatek_touch;protocol=https;branch=${KBR};name=nvttouch;destsuffix=src/private/google-modules/touch/novatek \
  ${AGM}/google-modules/nanohub;protocol=https;branch=${KBR};name=nanohub;destsuffix=src/private/google-modules/nanohub \
  ${AGM}/google-modules/sound/mcu_mic_codec;protocol=https;branch=${KBR};name=mcumic;destsuffix=src/private/google-modules/sound/mcu_mic_codec \
  ${AGM}/google-modules/amplifiers;protocol=https;branch=android-msm-eos-5.15-tm-wear-kr3-pixel-watch;name=amplifiers;destsuffix=src/private/google-modules/amplifiers \
  ${AGM}/google-modules/display/watch/mcu-offload;protocol=https;branch=${KBR};name=mcudisp;destsuffix=src/private/google-modules/display/watch/mcu-offload \
  ${AGM}/google-modules/bluetooth/broadcom;protocol=https;branch=${KBR};name=btbrcm;destsuffix=src/private/google-modules/bluetooth/broadcom \
  ${AGM}/google-modules/wlan/syna/dhd4381;protocol=https;branch=${KBR};name=synadhd;destsuffix=src/private/google-modules/wlan/syna/dhd4381 \
  ${AGM}/google-modules/rotary-encoders;protocol=https;branch=${KBR};name=rotary;destsuffix=src/private/google-modules/rotary-encoders \
  ${SW5100_MODULES_PATCHES} \
  file://0007-amplifiers-cs40l26-drive-reset-by-physical-level.patch \
  file://0008-amplifiers-cs40l26-codec-report-state-to-monaco-asoc.patch \
  file://0010-display-sde-connector-show-the-always-on-face-on-sol.patch \
  file://0011-touch-nt383x0-report-tap-to-wake-as-a-power-key-on-sol.patch \
  file://0012-display-sde-connector-advertise-the-normal-brightness-range-on-sol.patch \
  file://0013-nanohub-drop-packets-when-the-channel-is-closed.patch \
  file://0014-nanohub-update-channels-that-drop-packets-on-close.patch \
  file://0015-nanohub-per-channel-receive-quota-and-io_stats.patch \
  file://0016-dhd-register-the-primary-interface-with-the-platform-MAC.patch \
  file://mcu_display-Kbuild \
  file://sol_vidc_stub.c \
  file://sol-vidc-stub-Kbuild \
"
KBR = "android-msm-seluna-5.15-android14-wear"
# Every repo is pinned: sol's patches apply to these trees, and a moving
# revision builds different modules under the same package version. The
# connectivity revisions were found via Google's kernel manifest, branch
# android-msm-seluna-5.15-android14-qpr3 (no "-wear").
SRCREV_btbrcm = "30c9f3d04c698274f234c67afba82c19d2c5ca42"
SRCREV_synadhd = "b2da16bf1b0523c2e8c35e3cf2bcd47d608da6df"
SRCREV_audio = "2ee909f8d67c1418e84c2277476e5c9877a3f11a"
SRCREV_display = "bd5ba36e342a13247152598964f163d4b387e038"
SRCREV_graphics = "df85c99c4978e19c47a740ff616bad125a8756e2"
SRCREV_securemsm = "8c28e44bf54c65f6190dafeb6fef47a2a3e49092"
SRCREV_nvttouch = "e70ddd02dcc8ef99af37c6bc8742014fb7bbb2d9"
# socmsm carries usb_shim (google,extcon-usb-shim).
SRCREV_socmsm = "4f6333d68d301b7eeaaec45d179cbc79b325beff"
SRCREV_bms = "37a180d01e9d6f492f131959a43d576369c2fa5c"
# nanohub (sensor-hub MCU driver). Its CONFIG_NANOHUB_* gates are in no
# Kconfig; see modroot() and KMOD_MAKE. One pool of receive buffers feeds
# every MCU channel and a buffer returns only when its reader drains it, so a
# channel nobody reads strands the pool and the sensors die. 0013 and 0014 are
# Google's (android-msm-sw5100-5.15-android15-qpr2): the channels nothing
# here opens drop their packets. 0015 bounds what one open but stalled
# channel may hold.
SRCREV_nanohub = "3b5b064165681466aaab51984e88cc58bc3ed14d"
# mcu_mic_codec: the ASoC codec on nanohub's audio channel.
SRCREV_mcumic = "cf0ae0b466edeb0ff42185b701a9dfcabf054f30"
# Pinned to aurora's revision: sol's seluna branch is bazel-only and its
# cs40l26 does not bind here. Same CS40L26A (chip ID 0x40A260).
SRCREV_amplifiers = "06552df7596558c5b9b0fe1ad39fefc4ae116ef7"
SRCREV_mcudisp = "501680071c16f38dd3cbfdc5ff079965ad2a3fba"
# rotary-encoders: ots_pat9126, the crown's PixArt PAT9126 sensor driver.
SRCREV_rotary = "ed63f4e585bbad8d7f48a3b19fb8088999067cb9"
SRCREV_FORMAT = "audio_display_graphics_securemsm_socmsm_bms_nvttouch_nanohub_mcumic_amplifiers_mcudisp_btbrcm_synadhd_rotary"

# EXT_MODULES build order from build.config.sw5100 (M= dirs relative to S).
#
# Order matters: do_compile offers a module only the Module.symvers of the
# modules before it. The display chain is nanohub <- mcu_display <- msm_drm
# (mcu_display calls into nanohub; dsi_display.c calls
# mcu_display_register_panel_power_notifier()).
#
# Not built, because sol does not need them to boot or lacks the hardware:
#   video, bt, mm, mmrm, dataipa, datarmnet, datarmnet-ext, Qualcomm WLAN
#   (sol's is Broadcom), petc_input_filter. Their repos are not fetched, except
#   rotary-encoders (petc_input_filter's repo) for the crown's ots_pat9126.
#
# WLAN and BT are Synaptics/Broadcom on sol, not Qualcomm: the DT has
# /soc/wlan-gpios "android,syna_wlan" and /soc/btbcm "goog,nitrous", and stock
# loads synadhd4381.ko with BCM4381A1.hcd / fw_bcmdhd.bin. rfkill and btbcm are
# built in (CONFIG_RFKILL=y, CONFIG_BT_BCM=y in sw5100.fragment). The stock
# modules themselves cannot be reused (CRC mismatches, CFI symbols this kernel
# does not export).
EXT_MODULES = "\
  private/msm-google-modules/securemsm \
  private/google-modules/nanohub \
  private/google-modules/display/watch/mcu-offload/mcu_display \
  private/msm-google-modules/audio \
  private/msm-google-modules/display \
  private/msm-google-modules/graphics \
  private/google-modules/bms/misc \
  private/google-modules/bms \
  private/msm-google/drivers/power/supply/qcom \
  private/google-modules/soc/msm/drivers/extcon/google \
  private/google-modules/touch/novatek/nt383x0 \
  private/google-modules/rotary-encoders/ots_pat9126 \
  private/google-modules/bluetooth/broadcom \
  private/google-modules/wlan/syna/dhd4381 \
  private/google-modules/sound/mcu_mic_codec \
  private/google-modules/amplifiers/cs40l26 \
"

SW5100_MODULES_KCFLAGS = "-I${S}/private/google-modules/soc/msm/include/dtc -I${S}/private/google-modules/nanohub"
SW5100_MODULES_MAKE_ARGS = "CONFIG_TOUCHSCREEN_NT383x0=m"

# Make arguments where sol differs from modroot(), or where modroot() has
# no entry.
vendor_module_args() {
    case "$1" in
      # securemsm provides smcinvoke_dlkm + qseecom_dlkm (the TEE). Without
      # /dev/smcinvoke and /dev/qseecom the keymint HAL never registers,
      # keystore2 restart-storms ("Too many pending control messages") and the
      # container stalls before the composer starts.
      #
      # smcinvoke/compat/trace_smcinvoke.h hardcodes
      #   SMCINVOKE_TRACE_INCLUDE_PATH ../../../../../vendor/qcom/opensource/...
      # (the AOSP layout). It is #ifndef-guarded, so override it to "." and add
      # a matching -I; define_trace.h includes it with angle brackets.
      securemsm)
        echo "SSG_MODULE_ROOT=${S}/private/msm-google-modules/securemsm/ EXTRA_CFLAGS='-DSMCINVOKE_TRACE_INCLUDE_PATH=. -I${S}/private/msm-google-modules/securemsm/smcinvoke/compat -I${S}/private/msm-google-modules/securemsm/include'" ;;
      # Display needs both gates, and neither is in any Kconfig we merge:
      # CONFIG_DRM_MSM for the top-level `obj-$(CONFIG_DRM_MSM) += msm/`, and
      # CONFIG_ARCH_MONACO for msm/Kbuild's branch that includes
      # config/gki_monacodisp.conf and gki_monacodispconf.h. Without them no
      # .ko is built and the composer aborts in CreatePrimaryDisplay.
      #
      # Make variables, not a kernel fragment: CONFIG_DRM_MSM is a real
      # in-tree tristate, and in .config it would also build upstream msm.ko,
      # which binds the same qcom,sde-kms nodes.
      #
      # EXTRA_CFLAGS: mcu_display_exports.h is in the repo's include/ subdir,
      # not where msm/Kbuild's -I points.
      display)
        echo "DISPLAY_ROOT=${S}/private/msm-google-modules/display/ CONFIG_ARCH_MONACO=y CONFIG_DRM_MSM=y EXTRA_CFLAGS=-I${S}/private/google-modules/display/watch/mcu-offload/mcu_display/include" ;;
      # mcu_display: nanohub headers; Module.symvers chains via EXT_MODULES order.
      private/google-modules/display/watch/mcu-offload/mcu_display)
        echo "EXTRA_CFLAGS=-I${S}/private/google-modules/nanohub" ;;
      # nitrous: sol's Broadcom BT driver ("goog,nitrous", /soc/btbcm).
      # CONFIG_NITROUS=m comes from the bypassed wrapper Makefile. It links
      # logbuffer_* from bms/misc, which must stay ahead of it in EXT_MODULES.
      private/google-modules/bluetooth/broadcom)
        echo "CONFIG_NITROUS=m" ;;
      # syna dhd4381: sol's WLAN driver ("android,syna_wlan"). CONFIG_BCMDHD=m
      # turns the obj- line on (DRIVER_TYPE ?= $(CONFIG_BCMDHD)); the output is
      # synadhd4381.ko, as on stock. BCMDHD_ROOT comes from the bypassed wrapper.
      private/google-modules/wlan/syna/dhd4381)
        echo "CONFIG_BCMDHD=m BCMDHD_ROOT=${S}/private/google-modules/wlan/syna/dhd4381" ;;
    esac
}

do_compile:prepend() {
    # sign-file (rebuilt by modules_prepare) needs openssl-native's headers and
    # libs. Set them compiler-wide: overriding HOST_EXTRACFLAGS breaks dtc's
    # libfdt include.
    export C_INCLUDE_PATH="${STAGING_INCDIR_NATIVE}${C_INCLUDE_PATH:+:$C_INCLUDE_PATH}"
    export LIBRARY_PATH="${STAGING_LIBDIR_NATIVE}${LIBRARY_PATH:+:$LIBRARY_PATH}"

    # mcu-offload is bazel-only; give it a Kbuild before the module loop.
    MCUD=${S}/private/google-modules/display/watch/mcu-offload/mcu_display
    [ -d "$MCUD" ] || bbfatal "mcu_display source missing at $MCUD (SRC_URI/destsuffix wrong?)"
    install -m 0644 ${UNPACKDIR}/mcu_display-Kbuild "$MCUD/Kbuild"

    [ -f ${S}/private/google-modules/amplifiers/cs40l26/Makefile ] || \
        bbfatal "cs40l26 Makefile missing (SRC_URI/destsuffix or SRCREV_amplifiers wrong?)"
}

# sol_vidc_stub: a do-nothing driver for 5a00000.qcom,vidc. msm_video is not
# built, so that node is the one gcc-monaco consumer that never binds, gcc's
# sync_state never runs, and every clock the bootloader left on (USB, eMMC,
# two QUP engines, gpll0) stays on through suspend: 35 clocks at suspend
# instead of 8. Drop it once msm_video is built.
vendor_modules_extra() {
    VS=${S}/sol-vidc-stub
    install -d $VS
    install -m 0644 ${UNPACKDIR}/sol_vidc_stub.c $VS/sol_vidc_stub.c
    install -m 0644 ${UNPACKDIR}/sol-vidc-stub-Kbuild $VS/Kbuild
    ${KMOD_MAKE} M=$VS modules
}
