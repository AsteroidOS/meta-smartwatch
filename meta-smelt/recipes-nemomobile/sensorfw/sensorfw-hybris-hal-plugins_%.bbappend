FILESEXTRAPATHS:prepend:smelt := "${THISDIR}/sensorfw:"
SRC_URI:append:smelt = " file://60-smelt.conf"

do_install:append:smelt() {
    install -m 0644 ${UNPACKDIR}/60-smelt.conf ${D}${sysconfdir}/sensorfw/sensord.conf.d/60-smelt.conf
}
