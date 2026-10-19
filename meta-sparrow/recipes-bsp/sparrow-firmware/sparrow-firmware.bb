SUMMARY = "Firmware blobs for the Asus ZenWatch 2 WI501Q (sparrow) on the mainline kernel"
DESCRIPTION = "Extracts the Broadcom BCM43430 WiFi/BT firmware, the ADSP image and the \
touch/sensor-hub firmware from the stock Android /system image for the mainline \
kernel's brcmfmac, hci_bcm and q6v5_pas drivers."
LICENSE = "CLOSED"

# Same stock /system tarball as android_sparrow-lp.bb
SRC_URI = "https://dl.dropboxusercontent.com/s/0vcryg0esbz7698/system-sparrow-m.tar.gz"
SRC_URI[md5sum] = "581ddf4a53dfa9a350d561cf7ddabdc0"
SRC_URI[sha256sum] = "1c35baddfd28033f92faadda03bc4070397c8c22c4f95257e266a434ca0fb14a"

COMPATIBLE_MACHINE = "sparrow-mainline"
PACKAGE_ARCH = "${MACHINE_ARCH}"

S = "${UNPACKDIR}"

INHIBIT_PACKAGE_STRIP = "1"
INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
INHIBIT_DEFAULT_DEPS = "1"
# The ADSP images are Hexagon ELF files, not ARM binaries
INSANE_SKIP:${PN} += "arch"

FW_SRC = "${S}/system/etc/firmware"
FW_DST = "${D}${nonarch_base_libdir}/firmware"

do_install() {
    # WiFi: brcmfmac looks for brcmfmac43430-sdio.<board>.{bin,txt} first,
    # then the generic names. The .cal file is the NVRAM text.
    install -d ${FW_DST}/brcm
    install -m 0644 ${FW_SRC}/fw_bcmdhd.bin  ${FW_DST}/brcm/brcmfmac43430-sdio.asus,sparrow.bin
    install -m 0644 ${FW_SRC}/bcmdhd_aob.cal ${FW_DST}/brcm/brcmfmac43430-sdio.asus,sparrow.txt
    ln -s brcmfmac43430-sdio.asus,sparrow.bin ${FW_DST}/brcm/brcmfmac43430-sdio.bin
    ln -s brcmfmac43430-sdio.asus,sparrow.txt ${FW_DST}/brcm/brcmfmac43430-sdio.txt

    # Bluetooth: hci_bcm/btbcm requests brcm/BCM43430A1.hcd
    install -m 0644 ${FW_SRC}/bt/BCM4343A1_*.hcd ${FW_DST}/brcm/BCM43430A1.hcd

    # ADSP (sensors): split mdt/bNN image, path matches the device tree's firmware-name
    install -d ${FW_DST}/qcom/apq8026/asus/sparrow
    install -m 0644 ${FW_SRC}/adsp.mdt ${FW_SRC}/adsp.b?? ${FW_DST}/qcom/apq8026/asus/sparrow/

    # Touch controller and PNI sensor hub firmware, kept under their stock names
    install -m 0644 ${FW_SRC}/it7260.fw ${FW_SRC}/it7260.cfg ${FW_SRC}/em7184.fw ${FW_DST}/
}

FILES:${PN} = "${nonarch_base_libdir}/firmware"
