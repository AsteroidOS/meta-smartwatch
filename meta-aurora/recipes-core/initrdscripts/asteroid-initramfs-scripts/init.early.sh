#! /bin/sh
# Aurora early init hook: load the vendor module chain before the main init.sh
# touches block devices or USB. Stdout/stderr are captured to the kernel log by
# init.sh. Runs after /dev is up, before the sdcard is mounted.
#
# Aurora's 85+ SoC drivers are =m on this GKI kernel, including sdhci_msm
# (needed for /dev/mmcblk0pN to appear) and dwc3-msm (the USB UDC provider).

# vendor_kernel_boot ships .ko's at a FLAT /lib/modules/*.ko (no $(uname -r)
# subdir). busybox modprobe chdir()s into /lib/modules/$(uname -r), so symlink
# that back to the flat root; modules.dep there uses absolute paths that
# resolve regardless.
KREL=$(uname -r)
[ ! -e "/lib/modules/$KREL" ] && ln -sf . "/lib/modules/$KREL"

# Pre-load the extcon USB shim with the boot USB gate forced open. The DT
# default force-disables USB at boot ("disable-param:0x1"), which stops
# dwc3-msm from ever registering a UDC -- no UDC, no adb. The busybox modprobe
# ignores modprobe.d, so pass the param directly here.
echo "init.early: pre-loading google-extcon-usb-shim with USB gate forced open"
modprobe google-extcon-usb-shim usb_force_disable_boot=0

echo "init.early: loading aurora kernel modules from /etc/modules.load"
while read mod; do
    case "$mod" in ''|\#*) continue ;; esac
    modprobe "${mod%.ko}"
done < /etc/modules.load
echo "init.early: $(ls /sys/bus/platform/drivers/ 2>/dev/null | wc -l) platform drivers registered"

# Belt-and-braces: if the shim latched the gate via DT before our param
# applied, flip the runtime sysfs attr to force USB on.
for fd in /sys/devices/platform/soc/soc:extcon_usb_shim/force_disable \
          /sys/bus/platform/devices/soc:extcon_usb_shim/force_disable; do
    [ -e "$fd" ] && echo 0 > "$fd" && echo "init.early: USB gate opened via $fd"
done
