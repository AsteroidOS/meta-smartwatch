SUMMARY = "Downloads the harmony /system and /usr/include/android folders and installs them for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/scl/fi/85kp1t5brbfgcr29b2ylw/system-harmony.tar.xz?rlkey=m7tn2uijk4vwi57cmy06235y9&dl=1;downloadfilename=system-harmony.tar.xz"
SRC_URI[md5sum] = "4d27572bbfd5dcb8a6a2ea733ab7a101"
SRC_URI[sha256sum] = "d0a0d247e360acb88f2e3cff6b21b8ba1ad5d04433a5fe2b26a8f82fa753bb83"
PV = "lollipop"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "harmony|inharmony"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}/system-harmony"

PROVIDES += "virtual/android-system-image"
PROVIDES += "virtual/android-headers"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    install -d ${D}${libexecdir}/
    cp -r usr/libexec/* ${D}${libexecdir}/

    install -d ${D}${includedir}/android
    cp -r include/* ${D}${includedir}/android/

    install -d ${D}${libdir}/pkgconfig
    install -m 0644 ${D}${includedir}/android/android-headers.pc ${D}${libdir}/pkgconfig
    rm ${D}${includedir}/android/android-headers.pc
    cd ${D}
    ln -s /system/vendor vendor

    mkdir etc/
    ln -s /system/etc/firmware etc/firmware

    chmod +x ${D}/system/bin/*
}

do_package_qa() {
}

PACKAGES =+ "android-system android-headers"
FILES:android-system = "/system /vendor ${libexecdir} /etc/firmware"
FILES:android-headers = "${libdir}/pkgconfig ${includedir}/android"
EXCLUDE_FROM_SHLIBS = "1"
