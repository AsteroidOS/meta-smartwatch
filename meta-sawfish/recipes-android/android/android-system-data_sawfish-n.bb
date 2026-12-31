inherit gettext

SUMMARY = "Downloads the Huawei Watch 2 Bluetooth /system folder and installs it for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://dl.dropboxusercontent.com/scl/fi/yydumzncreijpdghjxyi2/system-sawfish-n.tar.gz?rlkey=b6funysw1pfcwc6muwhr1q9cz&dl=1;downloadfilename=system-sawfish-n.tar.gz \
    file://60-i2c.rules \
"
SRC_URI[md5sum] = "c3df11094d0b04fc6798a806d077fc74"
SRC_URI[sha256sum] = "9e7b1188a5ab88e9121dc3186ff3dd1a61faec6009009949fa992d160c679e2c"
PV = "nougat"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "sawfish"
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

    install -d ${D}/
    install -m 644 system/property_contexts ${D}/
}

# FIXME: QA Issue: Architecture did not match (40 to 164) on /work/dory-oe-linux-gnueabi/android/lollipop-r0/packages-split/android-system/system/vendor/firmware/adsp.b00 [arch]
do_package_qa() {
}

FILES:${PN} = "/system /vendor ${sysconfdir}/udev ${sysconfdir}/Tfa98xx.cnt /property_contexts"
EXCLUDE_FROM_SHLIBS = "1"
