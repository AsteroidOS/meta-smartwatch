SUMMARY = "Starts the WCNSS WLAN on hoki"
DESCRIPTION = "Links the prima configuration files from the vendor image into \
/lib/firmware, sets the factory MAC address, powers WCNSS up and loads wlan.ko \
before ConnMan starts."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"
COMPATIBLE_MACHINE = "hoki"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit systemd

SRC_URI = "file://hoki-wlan-start \
           file://hoki-wlan.service"
S = "${UNPACKDIR}"

SYSTEMD_SERVICE:${PN} = "hoki-wlan.service"

do_install() {
    install -Dm 0755 ${S}/hoki-wlan-start ${D}${libexecdir}/hoki-wlan-start
    install -Dm 0644 ${S}/hoki-wlan.service ${D}${systemd_system_unitdir}/hoki-wlan.service

    # The vendor links go through /mnt/vendor/persist, which android-init creates late.
    install -d ${D}${nonarch_base_libdir}/firmware/wlan/prima
    ln -s /vendor/etc/wifi/WCNSS_qcom_cfg.ini ${D}${nonarch_base_libdir}/firmware/wlan/prima/WCNSS_qcom_cfg.ini
    ln -s /persist/WCNSS_qcom_wlan_nv.bin ${D}${nonarch_base_libdir}/firmware/wlan/prima/WCNSS_qcom_wlan_nv.bin
    ln -s /persist/WCNSS_wlan_dictionary.dat ${D}${nonarch_base_libdir}/firmware/wlan/prima/WCNSS_wlan_dictionary.dat
}

FILES:${PN} += "${nonarch_base_libdir}/firmware/wlan/prima"
RDEPENDS:${PN} = "kernel-module-wlan kmod"
