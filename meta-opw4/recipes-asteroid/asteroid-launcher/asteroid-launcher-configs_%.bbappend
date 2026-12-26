FILESEXTRAPATHS:prepend:opw4 := "${THISDIR}/asteroid-launcher-configs:"
SRC_URI:append:opw4 = " file://kms-opw4.json"

do_install:append:opw4() {
    install -m 0644 ${UNPACKDIR}/kms-opw4.json ${D}/var/lib/environment/compositor/
}
