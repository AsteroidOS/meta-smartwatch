SUMMARY = "Provider for the Android IStats metrics interface that drops every atom"
DESCRIPTION = "Vendor daemons in the SW5100 Android container report metrics \
through android.frameworks.stats.IStats/default. Nothing in AsteroidOS reads \
them, but without a provider the clients wait for the service once a second \
forever. This registers the instance through libgbinder and discards the atoms."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://istats-sink.c \
           file://sw5100-istats-sink.service"
S = "${UNPACKDIR}"

DEPENDS = "libgbinder glib-2.0"
inherit pkgconfig systemd

do_compile() {
    ${CC} ${CFLAGS} ${LDFLAGS} -o istats-sink ${S}/istats-sink.c \
        $(pkg-config --cflags --libs libgbinder glib-2.0)
}

do_install() {
    install -D -m 0755 istats-sink ${D}${libexecdir}/istats-sink
    install -D -m 0644 ${S}/sw5100-istats-sink.service \
        ${D}${systemd_system_unitdir}/sw5100-istats-sink.service
}

SYSTEMD_SERVICE:${PN} = "sw5100-istats-sink.service"
RDEPENDS:${PN} = "libgbinder"
