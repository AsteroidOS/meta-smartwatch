# The base recipe (meta-asteroid) installs 20-device.conf from its own tree; the
# FILESEXTRAPATHS prepend below shadows it with this watch's drop-in, which the
# compositor environment dir reads after 00-default.conf and 10-platform.conf.
FILESEXTRAPATHS:prepend:dace := "${THISDIR}/asteroid-launcher-configs:"
