FILESEXTRAPATHS:prepend:skipjack := "${THISDIR}/${PN}:"
SRC_URI:append:skipjack = " file://0002-Disable-double-buffering.patch"
