SUMMARY = "Qualcomm prima WLAN driver for hoki"
DESCRIPTION = "The CodeLinaro prima driver (LA.UM.10.6.2) with software PTA, \
the driver family the stock hoki firmware ships, built out of tree as wlan.ko."
LICENSE = "ISC"
LIC_FILES_CHKSUM = "file://CORE/HDD/inc/wlan_hdd_main.h;beginline=1;endline=26;md5=7692d0637ca32118ead3cb480cff3f2f"
COMPATIBLE_MACHINE = "hoki"

inherit module kernel-module-split

SRC_URI = "git://github.com/Vicy-DE/vendor_qcom_opensource_wlan_prima.git;protocol=https;branch=hoki-asteroid"
SRCREV = "cc575b47002b3c127fccdfcce7055dba303a07d4"
PV = "3.0.11.85.9+git"
B = "${S}"

DEPENDS = "virtual/kernel"

EXTRA_OEMAKE = " KERNEL_SRC="${STAGING_KERNEL_DIR}" M="${S}""

RPROVIDES:${PN} += "kernel-module-wlan"
