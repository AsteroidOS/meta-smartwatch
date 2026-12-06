FILESEXTRAPATHS:prepend:pike := "${THISDIR}/android:"
SRC_URI:append:pike = " file://60-mtk-audio.rules"

do_install:append:pike() {
    cd ${D}
    ln -s system/vendor vendor

    install -d ${D}${sysconfdir}/udev/rules.d
    install -m 0644 ${UNPACKDIR}/60-mtk-audio.rules ${D}${sysconfdir}/udev/rules.d/
}

FILES:android-system:append:pike = " /vendor ${sysconfdir}/udev/rules.d/60-mtk-audio.rules"
