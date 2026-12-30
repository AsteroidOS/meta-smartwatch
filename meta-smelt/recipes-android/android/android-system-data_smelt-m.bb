inherit gettext

SUMMARY = "Downloads the Moto 360 2015 /system folder and installs it for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/s/zflv77ittn50il8/system-smelt-m.tar.gz;name=system"
SRC_URI[system.md5sum] = "c30ee9c73a69c7d50406500071768e41"
SRC_URI[system.sha256sum] = "ecc6262bec41e81cffc3321fad9fb0b890d57a4ee57023a99524c7634f97ddee"
PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "smelt"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    cd ${D}
    ln -s system/vendor vendor
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/dory-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

FILES:${PN} = "/system /vendor"
EXCLUDE_FROM_SHLIBS = "1"
