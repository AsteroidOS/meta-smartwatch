# Replace the hybris precondition (a no-op here: it gates on a
# /dev/.coldboot_done sentinel this container never produces) with the wait for
# the container's HALs, so the compositor does not race the composer's
# registration. See android-hal-ready.service.
RDEPENDS:${PN}:append:sw5100 = " sw5100-lxc-android"

do_install:append:sw5100() {
    ln -sf ${libexecdir}/android-hal-ready-wait ${D}/usr/bin/asteroid-launcher-precondition
}
