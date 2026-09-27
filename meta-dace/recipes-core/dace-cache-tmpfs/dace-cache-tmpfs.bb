SUMMARY = "dace: Qt shader cache in RAM, bounded persistent journal"
DESCRIPTION = "The compositor writes its shader cache under ~ceres and cannot \
create it when the rootfs is short of space, so ~/.cache and ~/.local live on \
tmpfs. Settings are not overlaid: dconf keeps them in ~/.config/dconf. The \
journal is capped here because it is the writer that grows without a bound on \
that partition."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"
COMPATIBLE_MACHINE = "dace"

SRC_URI = "file://home-ceres-.cache.mount \
           file://home-ceres-.local.mount \
           file://60-journal-size.conf"

do_install() {
    install -d ${D}${systemd_unitdir}/system
    install -d ${D}${sysconfdir}/systemd/system/local-fs.target.wants
    for m in home-ceres-.cache home-ceres-.local; do
        install -m 0644 ${UNPACKDIR}/$m.mount ${D}${systemd_unitdir}/system/$m.mount
        ln -sf ${systemd_unitdir}/system/$m.mount \
            ${D}${sysconfdir}/systemd/system/local-fs.target.wants/$m.mount
    done
    install -d ${D}${sysconfdir}/systemd/journald.conf.d
    install -m 0644 ${UNPACKDIR}/60-journal-size.conf \
        ${D}${sysconfdir}/systemd/journald.conf.d/
}

SYSTEMD_SERVICE:${PN} = "home-ceres-.cache.mount home-ceres-.local.mount"
FILES:${PN} = "${systemd_unitdir}/system/home-ceres-.cache.mount \
               ${systemd_unitdir}/system/home-ceres-.local.mount \
               ${sysconfdir}/systemd/system/local-fs.target.wants/home-ceres-.cache.mount \
               ${sysconfdir}/systemd/system/local-fs.target.wants/home-ceres-.local.mount \
               ${sysconfdir}/systemd/journald.conf.d/60-journal-size.conf"
