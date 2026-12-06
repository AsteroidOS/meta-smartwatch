inherit gettext

SUMMARY = "Downloads the TicWatch C2+ system folders and installs them for libhybris"
LICENSE = "CLOSED"
SRC_URI = "https://mowerk.net/asteroidos/skipjack/system-skipjack-gnss.tar.gz"
SRC_URI[md5sum] = "883a4479d82439906bf7662c63a5c515"
SRC_URI[sha256sum] = "d9b6edf841f7b8f9c9b76cc12f3c99b4264d962e0d3f003e03192174c3e27d63"
PV = "pie"

PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
COMPATIBLE_MACHINE = "skipjack"
INSANE_SKIP:${PN} = "ldflags dev-so already-stripped"
S = "${UNPACKDIR}"
B = "${S}"

PROVIDES += "virtual/android-system-partition"

do_install() {
    install -d ${D}/system/
    cp -r system/* ${D}/system/

    # The device tree routes the microphones to the codec's digital mic
    # inputs (DMIC1, DMIC2); record from DMIC1.
    sed -i 's/name="DEC1 MUX" value="ADC1"/name="DEC1 MUX" value="DMIC1"/' \
        ${D}/system/etc/mixer_paths_msm8909_pm8916.xml

    cd ${D}
    ln -s system/vendor vendor
}

do_package_qa() {
}

FILES:${PN} = "/system /vendor"
EXCLUDE_FROM_SHLIBS = "1"
