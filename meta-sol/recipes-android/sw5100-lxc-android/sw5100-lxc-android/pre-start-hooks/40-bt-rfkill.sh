#!/bin/sh
# Hand the Bluetooth rfkill switch to the Bluetooth HAL. Android's init gives
# /sys/class/rfkill/rfkill0 to the bluetooth user by NUMBER, which is right on
# stock, where the chip registers first. Here the WLAN driver registers before
# nitrous, so rfkill0 is a Wi-Fi switch and the HAL aborts with "Unable to open
# rfkill state" (vendor error 145) on every initialize. Match the switch by name.
for r in /sys/class/rfkill/rfkill*; do
    [ "$(cat "$r/name" 2>/dev/null)" = nitrous_bluetooth ] || continue
    chown 1002:3002 "$r/state" "$r/type" && chmod 0660 "$r/state" \
        && echo "bt-rfkill: $(basename "$r") (nitrous_bluetooth) handed to the bluetooth HAL"
done
exit 0
