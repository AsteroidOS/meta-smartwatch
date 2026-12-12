FILESEXTRAPATHS:prepend:catfish := "${THISDIR}/${PN}:"

SRC_URI:append:catfish = " file://nonplat_property_contexts \
    file://plat_property_contexts \
    file://default.prop"

do_install:append:catfish() {
    install -m 0644 ${UNPACKDIR}/nonplat* ${D}/
    install -m 0644 ${UNPACKDIR}/plat* ${D}/
    install -m 0644 ${UNPACKDIR}/default.prop ${D}/
}

FILES:${PN}:append:catfish = " /nonplat* /plat* /default.prop"

SRC_URI:append:catshark = " file://catshark-radio.rc file://catshark-radio-prepare.sh"

do_install:append:catshark() {
    cat ${UNPACKDIR}/catshark-radio.rc >> ${D}/init.rc
    install -m 0644 ${UNPACKDIR}/catshark-radio-prepare.sh ${D}/catshark-radio-prepare.sh
}

FILES:${PN}:append:catshark = " /catshark-radio-prepare.sh"
