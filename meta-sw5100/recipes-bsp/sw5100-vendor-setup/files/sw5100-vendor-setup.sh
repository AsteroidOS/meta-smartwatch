#!/bin/sh
# Once /vendor is mounted: bind each device in SW5100_FIRMWARE_REPROBE
# (/etc/default/sw5100-vendor-setup, "bus:driver:device" entries) that has no
# driver. A driver whose probe asks for firmware synchronously fails for good
# when it probes before /vendor exists; binding it again now succeeds. A device
# that is already bound, or whose driver is not loaded yet (it then probes with
# /vendor in place), is left alone.
. /etc/default/sw5100-vendor-setup

for entry in $SW5100_FIRMWARE_REPROBE; do
    bus=${entry%%:*}
    rest=${entry#*:}
    drv=${rest%%:*}
    dev=${rest#*:}
    if [ ! -e "/sys/bus/$bus/devices/$dev" ]; then
        echo "sw5100-vendor-setup: no $bus device $dev"
    elif [ -e "/sys/bus/$bus/devices/$dev/driver" ]; then
        echo "sw5100-vendor-setup: $dev already bound"
    elif [ ! -d "/sys/bus/$bus/drivers/$drv" ]; then
        echo "sw5100-vendor-setup: driver $drv not loaded, $dev left alone"
    elif echo "$dev" > "/sys/bus/$bus/drivers/$drv/bind" 2>/dev/null; then
        echo "sw5100-vendor-setup: bound $dev to $drv"
    else
        echo "sw5100-vendor-setup: binding $dev to $drv failed" >&2
    fi
done
exit 0
