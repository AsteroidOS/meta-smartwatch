FILESEXTRAPATHS:prepend:aurora := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:aurora = "aurora"

# Aurora's eMMC driver (sdhci_msm.ko), dwc3-msm and ~85 other vendor drivers
# are =m on this GKI kernel. init.early loads them (dependency-ordered list in
# modules.load, matching what UBPorts uses) before the main init mounts the
# sdcard or brings up USB. The base recipe installs init.early.sh -> /init.early
# and modules.load -> /etc/modules.load.
SRC_URI:append:aurora = " file://init.early.sh file://modules.load"
