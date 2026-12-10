SUMMARY = "sol: Broadcom WLAN setup (factory MAC, suspend power-save, WoWLAN)"
DESCRIPTION = "Three settings for sol's Broadcom BCM4381 WLAN (synadhd4381): \
sol-wlan-mac gives wlan0 the factory MAC the bootloader publishes in \
chosen/config/wlan_mac1 (otherwise the driver picks a random Broadcom \
test-OUI address per load and connman, which keys saved networks on the MAC, \
stops auto-connecting after a reboot); sol-wlan-suspendmode sends the DHD \
private command SETSUSPENDMODE 1 at display-off and 0 at display-on, as Wear \
OS does, so the associated chip listens at an extended DTIM interval with its \
packet filters engaged; a udev rule arms WoWLAN to keep the association across system \
suspend."
LICENSE = "GPL-2.0-only & GPL-3.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-2.0-only;md5=801f80980d171dd6425610833a22dbe6 \
                    file://${COMMON_LICENSE_DIR}/GPL-3.0-only;md5=c79ff39f19dfec6d293b95dea7b07891"

COMPATIBLE_MACHINE = "sol"
PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit systemd

SRC_URI = "file://sol-wlan-mac.sh \
           file://sol-wlan-mac.service \
           file://wl-privcmd.c \
           file://sol-wlan-suspendmode.sh \
           file://sol-wlan-suspendmode.service \
           file://60-sol-wlan-wowlan.rules"
S = "${UNPACKDIR}"

do_compile() {
    ${CC} ${CFLAGS} ${LDFLAGS} -o wl-privcmd ${S}/wl-privcmd.c
}

do_install() {
    install -d ${D}${bindir} ${D}${libexecdir} ${D}${systemd_system_unitdir}
    install -m 0755 ${B}/wl-privcmd ${D}${bindir}/
    install -m 0755 ${S}/sol-wlan-suspendmode.sh ${D}${bindir}/
    install -m 0755 ${S}/sol-wlan-mac.sh ${D}${libexecdir}/
    for u in sol-wlan-mac sol-wlan-suspendmode; do
        install -m 0644 ${S}/$u.service ${D}${systemd_system_unitdir}/
    done
    install -D -m 0644 ${S}/60-sol-wlan-wowlan.rules ${D}${nonarch_base_libdir}/udev/rules.d/60-sol-wlan-wowlan.rules
}

# rfkill lifts the soft block before wlan0 can come up; iw arms WoWLAN; the
# suspend-mode loop follows mce's display state over D-Bus.
RDEPENDS:${PN} = "rfkill iw dbus-tools mce"

SYSTEMD_SERVICE:${PN} = "sol-wlan-mac.service sol-wlan-suspendmode.service"
FILES:${PN} += "${nonarch_base_libdir}/udev/rules.d"
