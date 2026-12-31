inherit gettext

SUMMARY = "Downloads the Asus ZenWatch 2 /system folder and installs it for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/scl/fi/ltdtxgiwbe7qhcbbwza0j/system-wren-m.tar.gz?rlkey=apm9o2gxzk47o8lthaqq05ppm&dl=1;downloadfilename=system-wren-m.tar.gz"
SRC_URI[md5sum] = "26eaf0de9a347ec3316863e5c40f1bbd"
SRC_URI[sha256sum] = "e6d58838fc04fdb1710b833e658e3060fe1e20ef516f81670ce0a512a1ffec41"
PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "wren"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    cd ${D}
    ln -s system/vendor vendor
}

do_package_qa() {
}

FILES:${PN} = "/system /vendor"
EXCLUDE_FROM_SHLIBS = "1"
