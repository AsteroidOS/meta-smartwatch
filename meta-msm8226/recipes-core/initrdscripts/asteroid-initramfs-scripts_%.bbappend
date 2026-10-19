# machine.conf for the initramfs is generated from the machine config instead
# of being shipped per device. The mainline kernels debug over CDC ECM + telnet
# (macOS/Linux drive ECM natively; the watch serves 192.168.2.1 via DHCP,
# then telnet 192.168.2.15).
python __anonymous() {
    if 'msm8226-mainline' in d.getVar('MACHINEOVERRIDES').split(':') and not d.getVar('INITRAMFS_SDCARD_PARTITION'):
        bb.fatal("%s must set INITRAMFS_SDCARD_PARTITION" % d.getVar('MACHINE'))
}

do_install:append:msm8226-mainline() {
    printf '%s\n' \
        'sdcard_partition=${INITRAMFS_SDCARD_PARTITION}' \
        'usb_debug_function=ecm' \
        > ${D}/machine.conf
}
