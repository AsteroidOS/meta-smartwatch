FILESEXTRAPATHS:prepend := "${THISDIR}/mce:"

SRC_URI:append:msm8226-mainline = " file://60-battery-udev-msm8226.ini \
                                    file://61-autosuspend-policy-msm8226.conf"

# None of the msm8226 watches has an ambient light sensor. With the
# filter-brightness-als module loaded and no ALS reading, mce scales the
# display brightness as if it were pitch dark (7/255 on sparrow: the panel
# looks off and the watch seems dead). Drop the module.
do_install:append:msm8226-mainline() {
    sed -i 's/filter-brightness-als;//' ${D}${sysconfdir}/mce/10mce.ini
    grep -q "filter-brightness-als" ${D}${sysconfdir}/mce/10mce.ini && \
        bbfatal "filter-brightness-als still listed in 10mce.ini" || true

    # Battery device selection, see the comments in the ini file
    install -m 0644 ${UNPACKDIR}/60-battery-udev-msm8226.ini ${D}${sysconfdir}/mce/

    # Setting overrides (autosuspend policy), see the comments in the file
    install -m 0644 ${UNPACKDIR}/61-autosuspend-policy-msm8226.conf ${D}${sysconfdir}/mce/
}
