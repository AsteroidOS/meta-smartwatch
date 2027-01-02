SUMMARY = "Native NCI adapter for the Firefish NFC transport"
HOMEPAGE = "https://github.com/mer-hybris/nfcd-pn54x-plugin"
LICENSE = "BSD-3-Clause"
LIC_FILES_CHKSUM = "file://LICENSE;md5=678beb08439bfd8d1de3f5b42e0b526d"

SRC_URI = "git://github.com/mer-hybris/nfcd-pn54x-plugin.git;protocol=https;branch=master \
           file://0001-Support-opt-in-NCI-packet-sized-I2C-reads.patch \
           file://pn54x.conf \
           file://firefish-nfc-off.c \
           file://10-firefish-cleanup.conf"
SRCREV = "2d95c87fdb03776ef638d3dc37cb996c9cbeb82a"
PV = "1.0.3+git"
PR = "r1"
B = "${S}"

COMPATIBLE_MACHINE = "^firefish$"
PACKAGE_ARCH = "${MACHINE_ARCH}"
DEPENDS = "nfcd libncicore libnciplugin libglibutil glib-2.0"
RDEPENDS:${PN} = "nfcd"

inherit pkgconfig

EXTRA_OEMAKE = "CC='${CC}' AR='${AR}' KEEP_SYMBOLS=1 PLUGIN_DIR='${libdir}/nfcd/plugins'"

do_compile() {
    oe_runmake release
    ${CC} ${CPPFLAGS} ${CFLAGS} ${LDFLAGS} ${UNPACKDIR}/firefish-nfc-off.c -o firefish-nfc-off
}

do_install() {
    oe_runmake install DESTDIR=${D}
    install -d ${D}${sysconfdir}/nfcd/plugins
    install -m 0644 ${UNPACKDIR}/pn54x.conf ${D}${sysconfdir}/nfcd/plugins/pn54x.conf
    install -d ${D}${libexecdir} ${D}${systemd_system_unitdir}/nfcd.service.d
    install -m 0755 ${B}/firefish-nfc-off ${D}${libexecdir}/firefish-nfc-off
    sed 's|/usr/libexec/firefish-nfc-off|${libexecdir}/firefish-nfc-off|' \
        ${UNPACKDIR}/10-firefish-cleanup.conf > ${D}${systemd_system_unitdir}/nfcd.service.d/10-firefish-cleanup.conf
}

FILES:${PN} = "${libdir}/nfcd/plugins/pn54x.so ${sysconfdir}/nfcd/plugins/pn54x.conf \
               ${libexecdir}/firefish-nfc-off ${systemd_system_unitdir}/nfcd.service.d/10-firefish-cleanup.conf"
CONFFILES:${PN} = "${sysconfdir}/nfcd/plugins/pn54x.conf"
