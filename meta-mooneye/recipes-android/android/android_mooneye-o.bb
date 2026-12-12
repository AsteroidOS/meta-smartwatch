inherit gettext

SUMMARY = "Downloads the Ticwatch E & S /system and /usr/include/android folders and installs them for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/s/ubcsdhlbv09jxxo/system-mooneye.tar.gz \
           file://60-mtk-audio.rules \
          "
SRC_URI[md5sum] = "c1d225bca2257d13724600b3edac0e44"
SRC_URI[sha256sum] = "9c89cbbd9ececff94467912498b19b239a6b8f6a3a72927cf75d0400e391ac99"

# servicemanager aborts without SELinux, which the mooneye kernel doesn't have.
# The mooneye system image has no SELinux stubs, so take libselinux_stubs.so
# (built for Oreo) from the armv7 Oreo hybris tarball other watches use, and
# LD_PRELOAD it in init.rc. Only that one file is installed.
SRC_URI += "https://dl.dropboxusercontent.com/s/4d8pkmd62rxl464/hybris-o-msm8909.tar.gz;name=stubs;unpack=0"
SRC_URI[stubs.sha256sum] = "ddc725dd280d8c5f546ff47f727b67ea99def9a4883edeebfe0edfdc5a61a636"
PV = "oreo"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "mooneye"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

PROVIDES += "virtual/android-system-image"
PROVIDES += "virtual/android-headers"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    install -d ${D}/usr/
    cp -r usr/* ${D}/usr/

    install -d ${D}${includedir}/android
    cp -r include/* ${D}${includedir}/android/

    install -d ${D}${libdir}/pkgconfig
    install -m 0644 ${D}${includedir}/android/android-headers.pc ${D}${libdir}/pkgconfig
    rm ${D}${includedir}/android/android-headers.pc

    tar -xzf ${UNPACKDIR}/hybris-o-msm8909.tar.gz -O usr/libexec/hal-droid/system/lib/libselinux_stubs.so > ${WORKDIR}/libselinux_stubs.so
    install -D -m 0644 ${WORKDIR}/libselinux_stubs.so ${D}/usr/libexec/hal-droid/system/lib/libselinux_stubs.so

    cd ${D}
    ln -s system/vendor vendor

    install -d ${D}${sysconfdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/60-mtk-audio.rules ${D}${sysconfdir}/udev/rules.d/
}

do_package_qa() {
}

PACKAGES =+ "android-system android-headers"
FILES:android-system = "/system /vendor /usr ${sysconfdir}/udev"
FILES:android-headers = "${libdir}/pkgconfig ${includedir}/android"
EXCLUDE_FROM_SHLIBS = "1"
