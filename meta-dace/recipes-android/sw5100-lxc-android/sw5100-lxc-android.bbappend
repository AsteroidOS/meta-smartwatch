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
"

# lxc-android.service (meta-sw5100) orders itself after aurora-vendor-mount,
# which dace does not provide: dace-vendor-mount recreates the dm-linear
# tables and mounts /android/vendor + /system, and the container's start script
# bind-mounts them into the rootfs. Order the unit and its drop-in accordingly.
RDEPENDS:${PN}:append:dace = " dace-vendor-mount"

do_install:append:dace() {
    install -d ${D}${systemd_unitdir}/system/lxc-android.service.d
    install -m 0644 ${UNPACKDIR}/lxc-android.service.d/50-dace-vendor-mount.conf \
        ${D}${systemd_unitdir}/system/lxc-android.service.d/50-dace-vendor-mount.conf
}

FILES:${PN}:append:dace = " ${systemd_unitdir}/system/lxc-android.service.d/50-dace-vendor-mount.conf"
