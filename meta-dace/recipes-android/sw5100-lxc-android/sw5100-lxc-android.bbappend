# dace's data for the shared container (file formats: see
# sw5100-lxc-android-start.sh in meta-sw5100).
#
# mask-rc.list empties the vendor init files that would drive the USB gadget
# and the Pixel telemetry service: AsteroidOS owns configfs g1 end to end
# (usb-moded), and nothing consumes android.frameworks.stats here.
# delete-lines.list trims the CDSP/CVP remoteproc writes of init.qti.kernel.rc.
# props.list sets vendor.gralloc.disable_ubwc=1, which the stock build.prop
# leaves at 0: with UBWC buffers the only launcher-eligible SDE plane cannot
# scan them and drmModeAtomicCommit fails -EINVAL.
FILESEXTRAPATHS:prepend:dace := "${THISDIR}/${PN}:"

SRC_URI:append:dace = " \
    file://mask-rc.list \
    file://delete-lines.list \
    file://props.list \
    file://lxc-android.service.d \
    file://dace-lxc-prepare.sh \
    file://dace-lxc-hal-start.sh \
    file://dace-lxc-hal-start.service \
    file://dace-slate-mcu.sh \
    file://dace-slate-mcu.service \
    file://dace-bt-power.pl \
    file://dace-wlan.sh \
    file://dace-wlan.service \
"

# lxc-android.service (meta-sw5100) orders itself after aurora-vendor-mount,
# which dace does not provide: dace-vendor-mount recreates the dm-linear
# tables and mounts /android/vendor + /system, and the container's start script
# bind-mounts them into the rootfs. Order the unit and its drop-in accordingly.
RDEPENDS:${PN}:append:dace = " dace-vendor-mount"

# The composer and allocator services have no 'interface' line in their .rc, so
# Android init never starts them on its own; dace-lxc-hal-start drives them
# through ctl.start once hwservicemanager answers. The slate MCU (remoteproc2)
# provides the glink link the BT HAL and the crown talk to, and dace-lxc-prepare
# stages the QCA firmware and the powerstateservice .rc before init runs.
# WLAN bring-up (qcacld/icnss2) is gated on the slate MCU and the modem, and
# starts the container-side daemons; dace-wlan.service does that late in boot.
SYSTEMD_SERVICE:${PN}:append:dace = " dace-lxc-hal-start.service dace-slate-mcu.service dace-wlan.service"

do_install:append:dace() {
    install -m 0755 ${UNPACKDIR}/dace-lxc-prepare.sh ${D}${libexecdir}/dace-lxc-prepare.sh
    install -m 0755 ${UNPACKDIR}/dace-lxc-hal-start.sh ${D}${libexecdir}/dace-lxc-hal-start.sh
    install -m 0644 ${UNPACKDIR}/dace-lxc-hal-start.service \
        ${D}${systemd_unitdir}/system/dace-lxc-hal-start.service
    install -m 0755 ${UNPACKDIR}/dace-slate-mcu.sh ${D}${libexecdir}/dace-slate-mcu.sh
    install -m 0644 ${UNPACKDIR}/dace-slate-mcu.service \
        ${D}${systemd_unitdir}/system/dace-slate-mcu.service
    # The BT chip rails are not voted by the AP HAL when soc=slate.
    install -m 0755 ${UNPACKDIR}/dace-bt-power.pl ${D}${libexecdir}/dace-bt-power.pl
    install -m 0755 ${UNPACKDIR}/dace-wlan.sh ${D}${libexecdir}/dace-wlan.sh
    install -m 0644 ${UNPACKDIR}/dace-wlan.service \
        ${D}${systemd_unitdir}/system/dace-wlan.service

    install -d ${D}${systemd_unitdir}/system/lxc-android.service.d
    for f in 50-dace-vendor-mount.conf 50-dace-prepare.conf; do
        install -m 0644 ${UNPACKDIR}/lxc-android.service.d/$f \
            ${D}${systemd_unitdir}/system/lxc-android.service.d/$f
    done

    # BT firmware: dace-lxc-prepare stages the QCA files in /run, but the
    # container's /vendor is a bind clone of the vendor mount and a clone does
    # not carry submounts, so the staging dir has to be mounted by LXC itself.
    # The entry is applied on every container start, which puts the firmware in
    # /vendor/firmware before Android init launches the vendor HAL.
    echo "lxc.mount.entry = /run/dace-vendor-firmware vendor/firmware none bind,create=dir,optional 0 0" \
        >> ${D}${localstatedir}/lib/lxc/android/config
}

FILES:${PN}:append:dace = " \
    ${systemd_unitdir}/system/lxc-android.service.d/ \
    ${libexecdir}/dace-lxc-prepare.sh \
    ${libexecdir}/dace-lxc-hal-start.sh \
    ${libexecdir}/dace-slate-mcu.sh \
    ${libexecdir}/dace-bt-power.pl \
    ${libexecdir}/dace-wlan.sh \
    ${systemd_unitdir}/system/dace-lxc-hal-start.service \
    ${systemd_unitdir}/system/dace-slate-mcu.service \
    ${systemd_unitdir}/system/dace-wlan.service \
"
