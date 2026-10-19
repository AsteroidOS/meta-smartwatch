FILESEXTRAPATHS:prepend:msm8226-mainline := "${THISDIR}/usb-moded:"

# The mainline machines use the shared configfs stack (USB_MODED_STACK =
# "configfs" in msm8226-mainline.inc): generic init_gfs skeleton + configfs
# usb-moded.service from meta-asteroid.
SRC_URI:append:msm8226-mainline = " file://usb-moded.ini \
                                    file://msm8226-ecm.ini \
                                    file://developer_mode.ini \
                                    file://10-msm8226-mainline-fallback.conf"

do_install:append:msm8226-mainline() {
    # Default mode = developer_mode (SSH over USB ethernet). Shipped as the dynamic
    # config so it is not the delete-on-first-migration legacy usb-moded.ini
    # under /etc.
    install -d ${D}/var/lib/usb-moded/
    install -m 0644 ${UNPACKDIR}/usb-moded.ini ${D}/var/lib/usb-moded/usb-moded.ini

    # developer_mode over CDC ECM instead of RNDIS (see msm8226-ecm.ini)
    install -m 0644 ${UNPACKDIR}/msm8226-ecm.ini ${D}/etc/usb-moded/msm8226-ecm.ini
    install -m 0644 ${UNPACKDIR}/developer_mode.ini ${D}/etc/usb-moded/dyn-modes/developer_mode.ini

    # Force cable state connected (see drop-in comment) so rndis comes up
    # unconditionally until cable detection is wired up on mainline.
    install -d ${D}${systemd_system_unitdir}/usb-moded.service.d
    install -m 0644 ${UNPACKDIR}/10-msm8226-mainline-fallback.conf \
        ${D}${systemd_system_unitdir}/usb-moded.service.d/10-msm8226-mainline-fallback.conf
}

FILES:${PN}:append:msm8226-mainline = " ${systemd_system_unitdir}/usb-moded.service.d/10-msm8226-mainline-fallback.conf"
