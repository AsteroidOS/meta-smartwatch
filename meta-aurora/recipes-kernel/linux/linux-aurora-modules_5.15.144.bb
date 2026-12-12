require recipes-kernel/linux/linux-sw5100-modules.inc

SUMMARY = "Pixel Watch 2 (aurora) Qualcomm/Google vendor kernel modules"
DESCRIPTION = "Builds the sw5100 EXT_MODULES (audio/bt/dataipa/datarmnet/ \
display/graphics/mm/mmrm/securemsm/video/wlan...) from source against \
linux-aurora with the same clang + config, so vermagic/CRC/ABI match \
by construction (no KMI/AOSP-clang/prebuilt reuse). Repo set + revisions \
follow Google's kernel-platform repo manifest for this device \
(android.googlesource.com/kernel/manifest, branch \
android-msm-eos-5.15-tm-wear-kr3-dr-eos; google-modules/* pinned on the \
sibling -pixel-watch branch where noted)."
COMPATIBLE_MACHINE = "aurora"
# OE auto-appends "@PRSERV_PV_AUTOINC@+<every SRCREV concatenated>" to PKGV for
# a multi-SRCREV git recipe (package version-uniqueness), which is INDEPENDENT
# of PV/SRCPV — so the .ipk filename blew past the 255-byte NAME_MAX ("File
# name too long" in do_package_write_ipk) once the 18th repo (nvttouch) was
# added. Pin PKGV to a constant to stop the SRCREV-soup suffix. Source pinning
# is unaffected: the SRCREV_<name> lines pin every repo and bitbake task-hashes
# still track SRCREV changes; only the package version string is fixed.
require linux-aurora-version.inc
PV = "${AURORA_KERNEL_VERSION}"
PKGV = "${AURORA_KERNEL_VERSION}"

# Module repos laid out at the private/ paths build.config.sw5100 / the
# kernel-platform manifest expect (EXT_MODULES dirs live under
# private/msm-google-modules/, glue under private/google-modules/).
AGM = "git://android.googlesource.com/kernel"
SRC_URI = "\
  ${AGM}/msm-extra;protocol=https;branch=${KBR};name=audio;destsuffix=src/private/msm-google-modules/audio \
  ${AGM}/msm-modules/bt;protocol=https;branch=${KBR};name=bt;destsuffix=src/private/msm-google-modules/bt \
  ${AGM}/msm-extra/dataipa;protocol=https;branch=${KBR};name=dataipa;destsuffix=src/private/msm-google-modules/dataipa \
  ${AGM}/msm-modules/datarmnet;protocol=https;branch=${KBR};name=datarmnet;destsuffix=src/private/msm-google-modules/datarmnet \
  ${AGM}/msm-modules/datarmnet-ext;protocol=https;branch=${KBR};name=datarmnetext;destsuffix=src/private/msm-google-modules/datarmnet-ext \
  ${AGM}/msm-extra/display-drivers;protocol=https;branch=${KBR};name=display;destsuffix=src/private/msm-google-modules/display \
  ${AGM}/msm-modules/graphics;protocol=https;branch=${KBR};name=graphics;destsuffix=src/private/msm-google-modules/graphics \
  ${AGM}/msm-modules/mm;protocol=https;branch=${KBR};name=mm;destsuffix=src/private/msm-google-modules/mm \
  ${AGM}/msm-modules/mmrm;protocol=https;branch=${KBR};name=mmrm;destsuffix=src/private/msm-google-modules/mmrm \
  ${AGM}/msm-modules/securemsm;protocol=https;branch=${KBR};name=securemsm;destsuffix=src/private/msm-google-modules/securemsm \
  ${AGM}/msm-extra/video-driver;protocol=https;branch=${KBR};name=video;destsuffix=src/private/msm-google-modules/video \
  ${AGM}/msm-modules/wlan-platform;protocol=https;branch=${KBR};name=wlanplat;destsuffix=src/private/msm-google-modules/wlan/platform \
  ${AGM}/msm-modules/qcacld;protocol=https;branch=${KBR};name=qcacld;destsuffix=src/private/msm-google-modules/wlan/qcacld-3.0 \
  ${AGM}/msm-modules/qca-wfi-host-cmn;protocol=https;branch=${KBR};name=qcacmn;destsuffix=src/private/msm-google-modules/wlan/qca-wifi-host-cmn \
  ${AGM}/msm-modules/wlan-fw-api;protocol=https;branch=${KBR};name=wlanfwapi;destsuffix=src/private/msm-google-modules/wlan/fw-api \
  ${AGM}/google-modules/soc/msm;protocol=https;branch=android-msm-eos-5.15-tm-wear-kr3-pixel-watch;name=socmsm;destsuffix=src/private/google-modules/soc/msm \
  ${AGM}/google-modules/bms;protocol=https;branch=${KBR};name=bms;destsuffix=src/private/google-modules/bms \
  ${AGM}/google-modules/touch/novatek_touch;protocol=https;branch=${KBR};name=nvttouch;destsuffix=src/private/google-modules/touch/novatek \
  ${AGM}/google-modules/nanohub;protocol=https;branch=android-msm-eos-5.15-tm-wear-kr3-pixel-watch;name=nanohub;destsuffix=src/private/google-modules/nanohub \
  ${AGM}/google-modules/rotary-encoders;protocol=https;branch=android-msm-eos-5.15-tm-wear-kr3-pixel-watch;name=rotary;destsuffix=src/private/google-modules/rotary-encoders \
  ${AGM}/google-modules/sound/mcu_mic_codec;protocol=https;branch=android-msm-eos-5.15-tm-wear-kr3-pixel-watch;name=mcumic;destsuffix=src/private/google-modules/sound/mcu_mic_codec \
  ${AGM}/google-modules/amplifiers;protocol=https;branch=android-msm-eos-5.15-tm-wear-kr3-pixel-watch;name=amplifiers;destsuffix=src/private/google-modules/amplifiers \
  ${AGM}/google-modules/nfc;protocol=https;branch=android-msm-eos-5.15-tm-wear-kr3-pixel-watch;name=nfc;destsuffix=src/private/google-modules/nfc \
  ${SW5100_MODULES_PATCHES} \
  file://0002-icnss2-register-cnss-genl-family-for-ADRASTEA-too.patch \
  file://0003-bt-btpower-make-bt_clk_enable-idempotent.patch \
  file://0007-wlan-mgmt_txrx-drop-system-wakelock-so-S2R-can-arm-wow.patch \
  file://0008-nanohub-drop-packets-when-the-channel-is-closed.patch \
  file://0009-nanohub-update-channels-that-drop-packets-on-close.patch \
  file://0010-touch-nt38350-report-tap-to-wake-as-a-power-key.patch \
  file://0011-nanohub-per-channel-receive-quota-and-io_stats.patch \
"
KBR = "android-msm-eos-5.15-tm-wear-kr3-dr-eos"
SRCREV_audio       = "78c8eece9b0ee28d887176fe19b3dd77b80ffbdc"
SRCREV_bt          = "4abdd117b8ede17635959b2ac90a4b75d095368d"
SRCREV_dataipa     = "e6c725f81debef20fa8e0279ba46f576953d1e22"
SRCREV_datarmnet   = "b4a96e8a59d60f3189e2c9e545ed62f658c7823a"
SRCREV_datarmnetext = "10831c11185a84dfb56b5ebae968d1364277a2af"
SRCREV_display     = "4216bb955341b142b326a07a7a2d217450e4cb7f"
SRCREV_graphics    = "967881a258a5dccb137b209f204fe5709092dea0"
SRCREV_mm          = "03debc2f493a563eb2d7851bd5ceae46edb5194e"
SRCREV_mmrm        = "a197b8fe755b0e5521ee8aad6e405f8841ae06be"
SRCREV_securemsm   = "19299a41fbbcf3592508d01ecd3e0a6e13a20cb7"
SRCREV_nvttouch    = "ca758cbafad408e5120ecd77273325bd2e10e319"
SRCREV_video       = "ea6b16d14a7454c66e1089ef52350e96619e5216"
SRCREV_wlanplat    = "e117f3d6496cc3841b441a3864010e5286d45c79"
SRCREV_qcacld      = "287468e01cc187c230a1843829cb22b55e2e042b"
SRCREV_qcacmn      = "5e54d8c3174d8e785914cfaefe2f1fc7aa04ae61"
SRCREV_wlanfwapi   = "a9859f1dca58c88bb4887f580bf704b2242ce602"
# socmsm is pinned to the PIXEL-WATCH branch (aurora variant) — its
# build.config.sw5100 EXT_MODULES authoritatively includes 'usb_shim' (the
# google,extcon-usb-shim driver our DT requires). The dr-eos branch is a strict
# subset (LTE variant; lacks usb_shim). See SRC_URI override.
SRCREV_socmsm      = "7a2cd1649e49373ca24bd81d4fe89e7440db4ab5"
SRCREV_bms         = "51583026f264e7597808a16aa6809fb9279eb8c4"
# nanohub (sensor-hub MCU driver): Google-specific module pinned to the same
# pixel-watch branch as socmsm. Single-dir Kbuild; CONFIG_NANOHUB_* vars aren't
# in any Kconfig (invented for this tree) so we pass them via modroot + the
# corresponding `-DCONFIG_NANOHUB_*` flags via KMOD_MAKE's KCFLAGS (the source
# uses #ifdef gates on these names).
SRCREV_nanohub     = "58eca049cf800fee3f741fa34397f40dac7cb35d"
# rotary-encoders ships petc_input_filter (input event filter that hooks into
# nanohub via nanohub_register_listener) + ots_pat9126 (the crown's optical
# rotation sensor). We build petc_input_filter so the MCU's input-channel
# messages have a kernel-side consumer -- without it the MCU may sit in
# pre-handshake state and mcu_mgmtd retries the firmware-download cycle -- and
# ots_pat9126 for the crown.
SRCREV_rotary      = "73dc43decfde15cf3fd1623b39a5f8f4dfec4fc9"
# sound/mcu_mic_codec is the ASoC codec that consumes nanohub's audio channel.
# Same role as petc_input_filter on a different nanohub_io channel.
SRCREV_mcumic      = "94deec7a3e641a845ebe7468341e902d0d2304fa"
SRCREV_amplifiers  = "06552df7596558c5b9b0fe1ad39fefc4ae116ef7"
SRCREV_nfc         = "bcb7942606f436a41a487fb9b90b0ecf88c91e96"
SRCREV_FORMAT = "audio_bt_dataipa_datarmnet_datarmnetext_display_graphics_mm_mmrm_securemsm_video_wlanplat_qcacld_qcacmn_wlanfwapi_socmsm_bms_nvttouch_nanohub_rotary_mcumic_amplifiers"

# EXT_MODULES build order from build.config.sw5100 (M= dirs relative to S).
EXT_MODULES = "\
  private/msm-google-modules/mm/sync_fence \
  private/msm-google-modules/mm/hw_fence \
  private/msm-google-modules/mm/msm_ext_display \
  private/msm-google-modules/mmrm \
  private/msm-google-modules/securemsm \
  private/msm-google-modules/audio \
  private/msm-google-modules/display \
  private/msm-google-modules/graphics \
  private/msm-google-modules/video \
  private/msm-google-modules/bt \
  private/msm-google-modules/dataipa/drivers/platform/msm \
  private/msm-google-modules/datarmnet/core \
  private/msm-google-modules/datarmnet-ext/wlan \
  private/msm-google-modules/wlan/platform \
  private/google-modules/touch/novatek/nt38350 \
  private/msm-google-modules/wlan/qcacld-3.0 \
  private/google-modules/bms/misc \
  private/google-modules/bms \
  private/msm-google/drivers/power/supply/qcom \
  private/google-modules/soc/msm/usb_shim \
  private/google-modules/soc/msm/wlan_mac \
  private/google-modules/nanohub \
  private/google-modules/rotary-encoders/petc_input_filter \
  private/google-modules/rotary-encoders/ots_pat9126 \
  private/google-modules/sound/mcu_mic_codec \
  private/google-modules/amplifiers/cs40l26 \
  private/google-modules/nfc/nxp/snxxx \
"

KREL ?= "${AURORA_KERNEL_VERSION}"
