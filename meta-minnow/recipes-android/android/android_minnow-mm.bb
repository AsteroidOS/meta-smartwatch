inherit gettext

SUMMARY = "Downloads the Moto 360 /system and /usr/include/android folders and installs them for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261231/hybris-m-omap3.tar.gz;name=hybris;downloadfilename=hybris-m-omap3-20261231.tar.gz \
        https://dl.dropboxusercontent.com/s/8p1uo6t52glcel7/firmware-minnow.tar.gz;name=firmware"
SRC_URI[hybris.md5sum] = "27b38cd3377950d52227f130801213ac"
SRC_URI[hybris.sha256sum] = "5d634a228d3487fbf6881ab5f87ce87b33a4497056ff9f0da224e6bdfe5029c4"
SRC_URI[firmware.md5sum] = "c9807256b6a40673b3a62453d6196ff7"
SRC_URI[firmware.sha256sum] = "87e35b6848f4af1a08a287b6ef193e610ee3a69f15aeb2668b85e101b1a523ee"
PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "minnow"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

PROVIDES += "virtual/android-system-image"
PROVIDES += "virtual/android-headers"

do_install() {
    install -d ${D}/firmware/
    cp -r firmware/* ${D}/firmware/

    install -d ${D}/usr/
    cp -r usr/* ${D}/usr/

    install -d ${D}${includedir}/android
    cp -r include/* ${D}${includedir}/android/

    install -d ${D}${libdir}/pkgconfig
    install -m 0644 ${D}${includedir}/android/android-headers.pc ${D}${libdir}/pkgconfig
    rm ${D}${includedir}/android/android-headers.pc
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/dory-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

PACKAGES =+ "android-system android-headers"
FILES:android-system = "/usr /firmware"
FILES:android-headers = "${libdir}/pkgconfig ${includedir}/android"
EXCLUDE_FROM_SHLIBS = "1"
