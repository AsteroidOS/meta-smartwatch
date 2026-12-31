inherit gettext

SUMMARY = "Downloads the LG Watch Urbane 2nd Edition /system folder and installs it for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/scl/fi/5ow2ssdfxhahkw3pn8ha4/system-nemo-n.tar.gz?rlkey=tkbt23gmpzyspbdxvjy974ka4&dl=1;downloadfilename=system-nemo-n.tar.gz"
SRC_URI[md5sum] = "787d55d88d970d9f9d2e1d48f86c3bd6"
SRC_URI[sha256sum] = "a158c9bb5ea1ebe9022cdb56db4c4a0de7895e285017199c028451783298ffd9"
PV = "nougat"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "nemo"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    cd ${D}
    ln -s system/vendor vendor
    # The Qualcomm location libraries read /etc/gps.conf.
    install -d ${D}${sysconfdir}
    ln -s /system/etc/gps.conf ${D}${sysconfdir}/gps.conf
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/dory-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

FILES:${PN} = "/system /vendor ${sysconfdir}/gps.conf"
EXCLUDE_FROM_SHLIBS = "1"
