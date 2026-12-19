# SW5100 watches run an Android 13 base. pulseaudio-configs RDEPENDS on
# pulseaudio-modules-droid-jb2q for every hybris-machine, but jb2q's
# audio_policy_conf parser only handles Android <= 10 schemas. Swap jb2q for
# pulseaudio-modules-droid (RPROVIDED by the merhybris recipe) which parses
# A11+ schemas, plus the HIDL bridge and the audiosystem-passthrough helper
# that the A12+ binderized audio HAL needs.
RDEPENDS:${PN}:remove:sw5100 = "pulseaudio-modules-droid-jb2q"
RDEPENDS:${PN}:append:sw5100 = " pulseaudio-modules-droid pulseaudio-modules-droid-hidl audiosystem-passthrough"

FILESEXTRAPATHS:prepend:sw5100 := "${THISDIR}/files:"
SRC_URI:append:sw5100 = " file://android-hal-ready.conf"

do_install:append:sw5100() {
    install -d ${D}${systemd_user_unitdir}/pulseaudio.service.d
    install -m 0644 ${UNPACKDIR}/android-hal-ready.conf \
        ${D}${systemd_user_unitdir}/pulseaudio.service.d/60-android-hal-ready.conf
}

FILES:${PN}:append:sw5100 = " ${systemd_user_unitdir}/pulseaudio.service.d"
