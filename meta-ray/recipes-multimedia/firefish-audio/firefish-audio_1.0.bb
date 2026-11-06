SUMMARY = "Firefish native microphone routing and supervised idle cleanup"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://firefish-mic-idle.c \
           file://90-firefish-microphone.conf \
           file://10-firefish-audio-cleanup.conf"
S = "${UNPACKDIR}"
B = "${WORKDIR}/build"
COMPATIBLE_MACHINE = "^firefish$"
PACKAGE_ARCH = "${MACHINE_ARCH}"
DEPENDS = "alsa-lib"
RDEPENDS:${PN} = "alsa-conf pulseaudio-server pulseaudio-module-alsa-source"

do_compile() {
    ${CC} ${CPPFLAGS} ${CFLAGS} ${LDFLAGS} ${S}/firefish-mic-idle.c -lasound -o firefish-mic-idle
}

do_install() {
    install -d ${D}${libexecdir} ${D}${sysconfdir}/alsa/conf.d \
               ${D}${systemd_user_unitdir}/pulseaudio.service.d
    install -m 0755 ${B}/firefish-mic-idle ${D}${libexecdir}/firefish-mic-idle
    install -m 0644 ${S}/90-firefish-microphone.conf ${D}${sysconfdir}/alsa/conf.d/90-firefish-microphone.conf
    sed 's|/usr/libexec/firefish-mic-idle|${libexecdir}/firefish-mic-idle|' \
        ${S}/10-firefish-audio-cleanup.conf > ${D}${systemd_user_unitdir}/pulseaudio.service.d/10-firefish-audio-cleanup.conf
}

FILES:${PN} = "${libexecdir}/firefish-mic-idle ${sysconfdir}/alsa/conf.d/90-firefish-microphone.conf \
               ${systemd_user_unitdir}/pulseaudio.service.d/10-firefish-audio-cleanup.conf"
CONFFILES:${PN} = "${sysconfdir}/alsa/conf.d/90-firefish-microphone.conf"
