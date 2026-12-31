inherit gettext

SUMMARY = "Downloads the Asus Zenwatch 3 /system and /firmware folders and installs them for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/scl/fi/zwdpectz65egvcm14i0tm/system-swift-m.tar.gz?rlkey=aw6jb9mc5re1rsxxaplwci8aa&dl=1;downloadfilename=system-swift-m.tar.gz"
SRC_URI[md5sum] = "e172b45efd46a49571170bdc08007aad"
SRC_URI[sha256sum] = "12ce903c4e73970ba0bccec3dd86b8e11ec242229b70015ebdad95d5babf930b"
PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "swift"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    install -d ${D}/firmware/
    cp -r firmware/* ${D}/firmware/

    cd ${D}
    ln -s system/vendor vendor
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/dory-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

FILES:${PN} = "/system /vendor /firmware"
EXCLUDE_FROM_SHLIBS = "1"
