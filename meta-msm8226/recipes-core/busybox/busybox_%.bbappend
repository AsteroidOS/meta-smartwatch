FILESEXTRAPATHS:prepend:msm8226-mainline := "${THISDIR}/busybox:"

# usb-moded brings the developer_mode interface up with
# "ifconfig usb0 <addr> netmask <mask>" (usb_moded-network.c); the oe-core
# busybox defconfig has no ifconfig applet, so usb0 stayed down and the
# udhcpd it started had no address to serve. SSH over USB needs this.
SRC_URI:append:msm8226-mainline = " file://ifconfig.cfg"
