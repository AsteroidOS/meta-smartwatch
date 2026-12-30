inherit gettext

SUMMARY = "Downloads the Huawei Watch /system folder and installs it for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/s/j0s11jkpofx72m8/system-sturgeon-m.tar.gz;name=system \
    file://60-i2c.rules \
"
SRC_URI[system.md5sum] = "843743dce59007511051513385fa86a8"
SRC_URI[system.sha256sum] = "75388f6fa139c635411669cd67691cdaee04a18e6e809ad480d55dc81df26593"
PV = "marshmallow"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "sturgeon"
INSANE_SKIP:${PN} = "already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

do_install() {
    # Allow pulseaudio to control I2C devices, for speaker.
    install -d ${D}${sysconfdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/60-i2c.rules ${D}${sysconfdir}/udev/rules.d/

    install -d ${D}/system/
    cp -r system/* ${D}/system/

    cd ${D}
    ln -s system/vendor vendor
    # Make symlink for speaker functionality.
    ln -s /system/etc/Tfa98xx.cnt etc/Tfa98xx.cnt
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/dory-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

FILES:${PN} = "/system /vendor ${sysconfdir}/udev ${sysconfdir}/Tfa98xx.cnt"
EXCLUDE_FROM_SHLIBS = "1"
