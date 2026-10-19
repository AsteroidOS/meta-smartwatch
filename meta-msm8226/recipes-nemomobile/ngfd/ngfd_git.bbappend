FILESEXTRAPATHS:prepend:msm8226-mainline := "${THISDIR}/ngfd:"

SRC_URI:append:msm8226-mainline = " file://50-ffmemless.ini"

# Vibration on the msm8226 mainline machines comes from the PMIC vibrator
# (pm8xxx-vibrator, enabled in the device trees as &pm8226_vib): a force
# feedback input device that only advertises FF_RUMBLE. ngfd's ffmemless
# plugin drives it; the Android vibrator HAL plugin has nothing to talk to.
do_install:append:msm8226-mainline() {
    # Avoid the "unable to open plugin 'droid-vibrator'" error at every start.
    sed -i 's/droid-vibrator;//' ${D}/usr/share/ngfd/ngfd.ini

    # Rumble-only effect set, see the comments in the file.
    install -m 0644 ${UNPACKDIR}/50-ffmemless.ini ${D}/usr/share/ngfd/plugins.d/50-ffmemless.ini
}
