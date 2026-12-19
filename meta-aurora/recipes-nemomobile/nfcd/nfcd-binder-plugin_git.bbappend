# Start nfcd by default; its mce plugin keeps the controller off while the
# display is off.
do_install:append:aurora() {
    install -d ${D}${systemd_system_unitdir}/basic.target.wants
    ln -s ../nfcd.service ${D}${systemd_system_unitdir}/basic.target.wants/nfcd.service
}

FILES:${PN}:append:aurora = " ${systemd_system_unitdir}/basic.target.wants/nfcd.service"
