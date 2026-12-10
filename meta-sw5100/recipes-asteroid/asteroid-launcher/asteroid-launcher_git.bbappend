FILESEXTRAPATHS:prepend:sw5100 := "${THISDIR}/files:"

# Replace the hybris precondition (a no-op here: it gates on a
# /dev/.coldboot_done sentinel this container never produces) with one that
# waits for the container's display HAL to be binder-ready before the
# compositor starts. See android-hal-ready.service.
SRC_URI:append:sw5100 = " file://asteroid-launcher-precondition-sw5100"

do_install:append:sw5100() {
    install -m 0755 ${UNPACKDIR}/asteroid-launcher-precondition-sw5100 \
        ${D}/usr/bin/asteroid-launcher-precondition
}
