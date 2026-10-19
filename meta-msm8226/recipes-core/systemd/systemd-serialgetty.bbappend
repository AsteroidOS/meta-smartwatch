FILESEXTRAPATHS:prepend:msm8226-mainline := "${THISDIR}/systemd-serialgetty:"

# Bring-up debug console: root autologin on the USB CDC ACM getty (ttyGS0,
# added to the gadget by usb-moded's developer_mode, see the usb-moded
# bbappend). The root password is locked, so without autologin the getty is
# useless. Anyone with the USB cable gets a root shell -- acceptable while the
# msm8226 mainline port is being brought up, to be dropped (or gated on a
# developer-mode setting) before these machines ship.
SRC_URI:append:msm8226-mainline = " file://ttyGS0-autologin.conf"

do_install:append:msm8226-mainline() {
    install -d ${D}${systemd_system_unitdir}/serial-getty@ttyGS0.service.d
    install -m 0644 ${UNPACKDIR}/ttyGS0-autologin.conf \
        ${D}${systemd_system_unitdir}/serial-getty@ttyGS0.service.d/ttyGS0-autologin.conf
}

FILES:${PN}:append:msm8226-mainline = " ${systemd_system_unitdir}/serial-getty@ttyGS0.service.d"
