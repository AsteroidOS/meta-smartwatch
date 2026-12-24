SUMMARY = "Qualcomm prima WLAN driver for hoki"
DESCRIPTION = "The CodeLinaro prima driver (LA.UM.10.6.2.r1-02500-89xx.0) with \
software PTA, the driver family the stock hoki firmware ships, built out of \
tree as wlan.ko."
LICENSE = "ISC"
LIC_FILES_CHKSUM = "file://CORE/HDD/inc/wlan_hdd_main.h;beginline=1;endline=26;md5=7692d0637ca32118ead3cb480cff3f2f"
COMPATIBLE_MACHINE = "hoki"

inherit module kernel-module-split

SRC_URI = "git://git.codelinaro.org/clo/la/platform/vendor/qcom-opensource/wlan/prima.git;protocol=https;branch=wlan-driver.lnx.1.0.r47-rel \
           file://0001-Makefile-Build-out-of-tree-with-KERNEL_SRC-and-M.patch \
           file://0002-Kbuild-Define-WLAN_OPEN_SOURCE-for-out-of-tree-build.patch \
           file://0003-hdd-Look-up-the-station-adapter-before-the-SW-PTA-re.patch \
           file://0004-hdd-Initialize-and-flush-roc_work-for-station-adapte.patch \
           file://0005-hdd-Fix-the-sscanf-in-hdd_extract_assigned_int_from_.patch \
           file://0006-vos-Treat-a-NULL-channel-from-wcnss_open_channel-as-.patch \
           file://0007-sys-Answer-thread-probes-in-every-build.patch \
           file://0008-hdd-Do-not-advertise-SAE-by-default.patch \
           file://0009-csr-Use-PMF-with-capable-APs-when-the-supplicant-mak.patch \
           file://0010-pe-Take-the-PMF-state-of-a-reassociation-from-its-re.patch \
           file://0011-prima-Fix-the-non-debug-build.patch \
           "
SRCREV = "b37e85d656424fc199070eaf6dc54c6fa88efb55"
PV = "3.0.11.85.9+git"
B = "${S}"

DEPENDS = "virtual/kernel"

EXTRA_OEMAKE = " KERNEL_SRC="${STAGING_KERNEL_DIR}" M="${S}" BUILD_DEBUG_VERSION=0 PANIC_ON_BUG=0"

RPROVIDES:${PN} += "kernel-module-wlan"
