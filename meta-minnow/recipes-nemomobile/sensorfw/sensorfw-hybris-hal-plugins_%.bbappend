FILESEXTRAPATHS:prepend:minnow := "${THISDIR}/sensorfw:"
SRC_URI:append:minnow = " file://60-minnow.conf file://90-wristgesture.rules"

do_install:append:minnow() {
    install -m 0644 ${UNPACKDIR}/60-minnow.conf ${D}${sysconfdir}/sensorfw/sensord.conf.d/60-minnow.conf
    install -d ${D}${sysconfdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/90-wristgesture.rules ${D}${sysconfdir}/udev/rules.d/90-wristgesture.rules
}
