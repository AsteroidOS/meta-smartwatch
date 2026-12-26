# sol's data for the shared Android container, and sol's two systems: the
# Halium A13 system libhybris runs against on the host (the Halium-13 bundle's
# image, as hybris-system.img), and the container's own Android 14 system.
#
# sol's own stock Android 14 /system cannot be used under libhybris: libhybris
# skips libc.so's constructors and stock A14 bionic then dereferences NULL
# before main(). A13 init in turn cannot parse sol's A14 vendor files, so the
# container runs sol's stock Android 14 system with APEXes flattened, SELinux
# labels applied and two Halium shims added.
#
# Also shipped here, until sol has a Halium system built against its own A14
# vendor:
#  - hybris-lib-overlay: an AIDL-capable libhwc2_compat_layer.so (built from
#    Halium's libhybris in a Halium 14 tree) overlaid into the Halium system,
#    because sol's composer is AIDL composer3 and the image's layer is HIDL-only;
#  - pre-start.d/50-sensors-hidl.sh: the HIDL sensors multihal front-end built
#    from AOSP, bound over the AIDL one, because sensorfw is a HIDL client;
#  - android-audio-policy: the vendor audio policy, filtered for
#    module-droid-card (see the script).
#
# The always-on face is drawn by the vendor's displayoffload HAL (its rc in
# overlay/, the display mux handed to it by pre-start.d/40-display-select.sh).
FILESEXTRAPATHS:prepend:sol := "${THISDIR}/${PN}:${THISDIR}/files:"

LICENSE:sol = "GPL-3.0-only & Apache-2.0 & Proprietary"
LIC_FILES_CHKSUM:append:sol = " \
    file://${COMMON_LICENSE_DIR}/Apache-2.0;md5=89aea4e17d99a7cacdbeed46a0096b10 \
    file://${COMMON_LICENSE_DIR}/Proprietary;md5=0557f9d92cf58f2ccdd50f62f8ac0b28"

SRC_URI:append:sol = " \
    file://mask-rc.list \
    file://disable-services.list \
    file://delete-lines.list \
    file://props.list \
    file://overlay \
    file://pre-start-hooks \
    file://android.hardware.sensors@2.1-multihal.xml \
    file://android-hybris.mount \
    file://hybris-apex.service \
    file://hybris-apex.sh \
    file://hybris-lib-overlay.service \
    file://hybris-lib-overlay.sh \
    file://android-audio-policy.service \
    file://android-audio-policy.sh \
    file://lxc-android-sol.conf \
    file://bluebinder-sol.conf \
    https://mowerk.net/asteroidos/sol/sol-halium-a14-1.0.img.zst;name=container;unpack=0 \
    https://mowerk.net/asteroidos/sol/sol-sensors-hidl-1.0.tar.gz;name=sensorshidl;subdir=sensors-hidl \
    https://mowerk.net/asteroidos/sol/sol-hwc2-aidl-1.0.tar.gz;name=hwc2aidl;subdir=hwc2-aidl \
"
SRC_URI[container.sha256sum] = "8029777c0a85e7b810f0290fc1970436344a8ba14bcce902f68b6972113bc4b8"
SRC_URI[sensorshidl.sha256sum] = "d2aa498f93db27cba808437f685a6fad21545b2c4633267b0af9c773d2409b89"
SRC_URI[hwc2aidl.sha256sum] = "cf0cf7e2ba81c137901d410205c501323bb305d9854397a5f9fb2ca906fbdf28"

RDEPENDS:${PN}:append:sol = " zstd"
PACKAGE_WRITE_DEPS:append:sol = " zstd-native"

do_install:append:sol() {
    d=${D}${localstatedir}/lib/lxc/android
    mv $d/android-rootfs.img $d/hybris-system.img
    # The container image is 2.2 GB unpacked. opkg on 32-bit ARM stores a
    # package's installed size in an unsigned long and prints it signed, so a
    # package over 2 GiB gets a negative Installed-Size that it then fails to
    # parse. Ship it compressed; pkg_postinst unpacks it.
    install -m 0644 ${UNPACKDIR}/sol-halium-a14-1.0.img.zst $d/android-rootfs.img.zst

    s=${D}${datadir}/sw5100-lxc-android
    install -d $s/sensors-hidl $s/hybris-lib-overlay
    install -m 0755 "${UNPACKDIR}/sensors-hidl/android.hardware.sensors@2.1-service.multihal" $s/sensors-hidl/
    install -m 0644 "${UNPACKDIR}/android.hardware.sensors@2.1-multihal.xml" $s/sensors-hidl/
    install -m 0644 ${UNPACKDIR}/sensors-hidl/README.txt $s/sensors-hidl/
    for f in libhwc2_compat_layer.so android.hardware.graphics.composer@2.4.so \
             android.hardware.graphics.composer3-V4-ndk.so README.txt; do
        install -m 0644 ${UNPACKDIR}/hwc2-aidl/$f $s/hybris-lib-overlay/
    done

    for f in hybris-apex hybris-lib-overlay android-audio-policy; do
        install -m 0755 ${UNPACKDIR}/$f.sh ${D}${libexecdir}/$f
    done
    for f in android-hybris.mount hybris-apex.service hybris-lib-overlay.service \
             android-audio-policy.service; do
        install -m 0644 ${UNPACKDIR}/$f ${D}${systemd_unitdir}/system/$f
    done
    install -d ${D}${systemd_unitdir}/system/lxc-android.service.d
    install -m 0644 ${UNPACKDIR}/lxc-android-sol.conf \
        ${D}${systemd_unitdir}/system/lxc-android.service.d/50-sol.conf
    install -m 0644 ${UNPACKDIR}/bluebinder-sol.conf \
        ${D}${systemd_unitdir}/system/bluebinder.service.d/60-sol.conf
}

# Runs at rootfs time ($D set) and on the watch. Unpack beside the image and
# rename over it: the old one may be loop-mounted by a running container.
pkg_postinst:${PN}:append:sol() {
    d=$D${localstatedir}/lib/lxc/android
    if [ -f $d/android-rootfs.img.zst ]; then
        zstd -d -q -f $d/android-rootfs.img.zst -o $d/android-rootfs.img.new &&
            mv -f $d/android-rootfs.img.new $d/android-rootfs.img &&
            rm -f $d/android-rootfs.img.zst || { rm -f $d/android-rootfs.img.new; exit 1; }
    fi
}

pkg_postrm:${PN}:append:sol() {
    case "$1" in
        remove|purge) rm -f $D${localstatedir}/lib/lxc/android/android-rootfs.img ;;
    esac
}

SYSTEMD_SERVICE:${PN}:append:sol = " android-hybris.mount hybris-apex.service \
    hybris-lib-overlay.service android-audio-policy.service"
FILES:${PN}:append:sol = " \
    ${libexecdir}/hybris-apex \
    ${libexecdir}/hybris-lib-overlay \
    ${libexecdir}/android-audio-policy \
    ${systemd_unitdir}/system/android-hybris.mount \
    ${systemd_unitdir}/system/hybris-apex.service \
    ${systemd_unitdir}/system/hybris-lib-overlay.service \
    ${systemd_unitdir}/system/android-audio-policy.service \
    ${systemd_unitdir}/system/lxc-android.service.d \
    ${systemd_unitdir}/system/bluebinder.service.d/60-sol.conf"
