#!/bin/sh
# Start the graphics HAL services of the Android container.
#
# WHY IT IS NEEDED: the T5 vendor .rc files declare the services
# (vendor.qti.hardware.display.composer / .allocator) but WITHOUT the
# 'interface' line, so the 'ctl.interface_start' that hwservicemanager emits for
# every getService() is not mapped to any service and init does NOT start them.
# Without them, libhybris/lipstick cannot create the composer client or allocate
# buffers -> the compositor blocks and the screen stays black (even if the CRTC
# is enabled and wayland-0 exists).
#
# The porting documentation calls this "starting the right android boot
# services". They are launched with the Android init's own mechanism (ctl.start),
# which respects SELinux, via lxc-attach (ABSOLUTE path: the container has no
# /bin/sh).
set -u
for i in $(seq 1 60); do
    # wait for the container to have hwservicemanager
    if lxc-attach -n android -- /system/bin/getprop 2>/dev/null | grep -q .; then
        break
    fi
    sleep 2
done

for svc in vendor.qti.hardware.display.allocator vendor.qti.hardware.display.composer; do
    lxc-attach -n android -- /system/bin/setprop ctl.start "$svc" 2>/dev/null
    echo "dace-lxc-hal-start: ctl.start $svc"
    sleep 2
done

# ─────────── BLUETOOTH (aurora path: vendor HAL + bluebinder) ───────────
# The Qualcomm BT HAL (/vendor/bin/hw/android.hardware.bluetooth@1.0-service-qti)
# is the one that does the whole real WCN3988 bring-up: chip power-up via
# /dev/btpower, wakeup + baud change over the UART (/dev/ttyHS0 with
# /sys/class/tty/ttyHS0/device/hs_uart_operation) and firmware download
# apbtfw11.tlv/apnv11.bin. bluebinder (host) consumes it over binder/hci_vhci.
# Its .rc has NO 'interface' line -> like allocator/composer, it must be started
# with ctl.start (the hwservicemanager ctl.interface_start does not map it and
# bluebinder stays in 'Waiting for bluetooth service' forever).
#
# TWO permissions that must be fixed:
#  - the CONTAINER's /dev/ttyHS0 is crw------- root root (the host ueventd does
#    not rule the container's /dev tmpfs; stock has no rule for ttyHS0). The HAL
#    runs as user 'bluetooth' -> EACCES opening the UART.
#  - /sys/class/tty/ttyHS0/device/hs_uart_operation is -rw-r--r-- root root (it
#    is created by msm_geni_serial) and the HAL needs to write it -> EACCES.
# Without these two the HAL dies with 'UART INIT failed'.
lxc-attach -n android -- /system/bin/toybox chmod 0666 /dev/ttyHS0 2>/dev/null \
    && echo "dace-lxc-hal-start: /dev/ttyHS0 -> 0666 (container)"
lxc-attach -n android -- /system/bin/toybox chmod 0666 /sys/class/tty/ttyHS0/device/hs_uart_operation 2>/dev/null \
    && echo "dace-lxc-hal-start: hs_uart_operation -> 0666 (container)"
lxc-attach -n android -- /system/bin/setprop ctl.start vendor.bluetooth-1-0-qti 2>/dev/null
sleep 3
lxc-attach -n android -- /system/bin/getprop init.svc.vendor.bluetooth-1-0-qti 2>/dev/null \
    | sed 's/^/dace-lxc-hal-start: BT HAL init.svc.vendor.bluetooth-1-0-qti=/'

# ─────────────────── BATTERY: smblite EARLY ───────────────────
# In stock `qpnp-smblite-main` goes in the ramdisk (long before the MCU). The
# remote-FG registers for GMI_SLATE_EVENT_QBG and requests data; if the MCU only
# streams to clients registered before its boot, loading it late
# (dace-slate-mcu) would not be enough.
#
# It imports the seb_* symbols of the slate events bridge
# (seb_register_for_slate_event, seb_send_event_to_slate,
# seb_unregister_for_slate_event), and nothing pulls that bridge in by itself
# (only its rpmsg sibling carries a device alias), so it is modprobed first. The
# symbols come with CRCs, so a plain insmod of our module is enough.
#
# Requires the DTB with `dpdm-supply` removed from the smblite node
# (dace-boot-images), otherwise the probe hangs in devm_regulator_get("dpdm").
modprobe slate_events_bridge 2>/dev/null
modprobe gvotable 2>/dev/null
KREL=$(uname -r)
if ! grep -q '^qpnp_smblite_main ' /proc/modules; then
    if [ -e "/lib/modules/$KREL/vendor/qpnp-smblite-main.ko" ]; then
        insmod "/lib/modules/$KREL/vendor/qpnp-smblite-main.ko" 2>/dev/null \
            && echo "dace-lxc-hal-start: smblite loaded (battery psy early)" \
            || echo "dace-lxc-hal-start: warning, could not load smblite"
    else
        echo "dace-lxc-hal-start: warning, missing /lib/modules/$KREL/vendor/qpnp-smblite-main.ko"
    fi
fi

# Check: that the service responds (the client requests it over the bus)
sleep 5
lxc-attach -n android -- /system/bin/sh -c '
    for s in allocator composer; do
        if ps -A 2>/dev/null | grep -q "$s-service"; then echo "dace-hal: $s-service RUNNING"; else echo "dace-hal: $s-service MISSING"; fi
    done' 2>/dev/null
