inherit gettext

SUMMARY = "Downloads the Asus ZenWatch 2 /system folder and installs it for libhybris"
LICENSE = "CLOSED"

SRC_URI = "https://dl.dropboxusercontent.com/s/0vcryg0esbz7698/system-sparrow-m.tar.gz;name=system"
SRC_URI[system.md5sum] = "581ddf4a53dfa9a350d561cf7ddabdc0"
SRC_URI[system.sha256sum] = "1c35baddfd28033f92faadda03bc4070397c8c22c4f95257e266a434ca0fb14a"

PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "sparrow"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    cd ${D}
    ln -s system/vendor vendor
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/sparrow-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

FILES:${PN} = "/system /vendor"
EXCLUDE_FROM_SHLIBS = "1"
