FILESEXTRAPATHS:prepend:hoki := "${THISDIR}/sensorfw:"
SRC_URI:append:hoki = " file://60-hoki.conf"

do_install:append:hoki() {
    install -d ${D}${sysconfdir}/sensorfw/sensord.conf.d
    install -m 0644 ${UNPACKDIR}/60-hoki.conf ${D}${sysconfdir}/sensorfw/sensord.conf.d/60-hoki.conf
}
