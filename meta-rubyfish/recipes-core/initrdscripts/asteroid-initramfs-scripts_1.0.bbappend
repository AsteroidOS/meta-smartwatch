FILESEXTRAPATHS:prepend:rubyfish := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:rubyfish = "rubyfish"

RDEPENDS:${PN}:append:rubyfish = " msm-fb-refresher"
