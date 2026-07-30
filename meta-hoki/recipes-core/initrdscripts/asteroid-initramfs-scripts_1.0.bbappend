FILESEXTRAPATHS:prepend:hoki := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:hoki = "hoki"

RDEPENDS:${PN}:append:hoki = " msm-fb-refresher"
