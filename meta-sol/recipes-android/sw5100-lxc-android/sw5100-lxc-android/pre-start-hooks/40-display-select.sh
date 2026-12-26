#!/bin/sh
# The displayoffload HAL (uid 1000) switches the panel between the AP and the
# MCU through this node, which the kernel creates root:root 0660; without it
# the HAL exits with EACCES every 5 s and the always-on face stays black.
# Harmless if absent.
for mux in /sys/devices/virtual/display/display_comms/display_select \
           /sys/devices/virtual/nanohub/nanohub_comms/display_select; do
    [ -e "$mux" ] || continue
    chown 1000:1000 "$mux" && chmod 0660 "$mux" && echo "display-select: $mux handed to system"
done
exit 0
