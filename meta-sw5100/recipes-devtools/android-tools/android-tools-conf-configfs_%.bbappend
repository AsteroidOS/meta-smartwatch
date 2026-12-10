FILESEXTRAPATHS:prepend:sw5100 := "${THISDIR}/files:"

# The device has its own configfs gadget setup (init_gfs.service and
# adbd-prepare.service in its usb-moded bbappend). The upstream drop-in
# shipped by this recipe (10-adbd-configfs.conf) would create a competing
# `adb` gadget and bind the UDC to it, breaking rootfs adb. Layer a
# higher-priority drop-in that clears its hooks.
SRC_URI:append:sw5100 = " file://99-sw5100-no-configfs.conf"

do_install:append:sw5100() {
    install -d ${D}${systemd_unitdir}/system/android-tools-adbd.service.d
    install -m 0644 ${UNPACKDIR}/99-sw5100-no-configfs.conf \
        ${D}${systemd_unitdir}/system/android-tools-adbd.service.d/99-sw5100-no-configfs.conf
}

FILES:${PN}:append:sw5100 = " \
    ${systemd_unitdir}/system/android-tools-adbd.service.d/99-sw5100-no-configfs.conf"
