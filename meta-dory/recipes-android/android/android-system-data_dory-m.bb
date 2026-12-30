inherit gettext

SUMMARY = "Downloads the LG G Watch /system folder and installs it for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/s/pny53u172fyheh4/system-dory-m.tar.gz;name=system"
SRC_URI[system.md5sum] = "5069fb9da1f987c113ea626d45e294eb"
SRC_URI[system.sha256sum] = "b9b5759af1c9bd73fddddaa61f2339a08796a06fa343d2d2ffde7234af83b8fc"
PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "dory"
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
