inherit gettext

SUMMARY = "Downloads the LG Watch Urbane /system folder and installs it for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/scl/fi/vqk48e2ir6fievpkugzgm/system-bass-m.tar.gz?rlkey=53r6jyawxs3umofc6r686zmkg&dl=1;downloadfilename=system-bass-m.tar.gz"
SRC_URI[md5sum] = "dcbc3d122b1087ad3cfe81e3c17d0536"
SRC_URI[sha256sum] = "8c654048054cb2d699f022eede0d5b98a5cee45b2e79011023c1ef29997d62d7"
PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "bass"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    cd ${D}
    ln -s system/vendor vendor

    mkdir etc/
    ln -s /system/etc/firmware etc/firmware
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/bass-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

FILES:${PN} = "/system /vendor /etc"
EXCLUDE_FROM_SHLIBS = "1"
