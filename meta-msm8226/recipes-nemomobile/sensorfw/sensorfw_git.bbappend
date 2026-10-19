FILESEXTRAPATHS:prepend:msm8226-mainline := "${THISDIR}/sensorfw:"

SRC_URI:append:msm8226-mainline = " file://primaryuse-iio.conf"

# The mainline machines have no Android sensor HAL: sensorfwd reads the
# kernel's Industrial I/O devices directly (sensorfw's iioadaptor polls the
# in_*_raw sysfs files). The config names the IIO device to use per sensor.
do_install:append:msm8226-mainline() {
    install -d ${D}${sysconfdir}/sensorfw
    install -m 0644 ${UNPACKDIR}/primaryuse-iio.conf ${D}${sysconfdir}/sensorfw/primaryuse.conf
}
