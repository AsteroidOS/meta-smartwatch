#!/bin/sh
# Start the remote processors listed in SW5100_START_REMOTEPROCS
# (/etc/default/sw5100-remoteproc-start), each matched on the end of its
# /sys/class/remoteproc/*/name (e.g. remoteproc-adsp for
# 3000000.remoteproc-adsp), so the remoteprocN numbering does not matter.
# Their firmware comes from firmware_class.path on the kernel command line.
. /etc/default/sw5100-remoteproc-start

rc=0
for want in $SW5100_START_REMOTEPROCS; do
    found=
    for r in /sys/class/remoteproc/remoteproc*; do
        name=$(cat "$r/name" 2>/dev/null)
        case "$name" in *"$want") ;; *) continue ;; esac
        found=1
        if [ "$(cat "$r/state" 2>/dev/null)" = running ]; then
            echo "sw5100-remoteproc-start: $name already running"
        elif echo start > "$r/state"; then
            echo "sw5100-remoteproc-start: started $name ($(basename "$r"))"
        else
            echo "sw5100-remoteproc-start: starting $name failed" >&2
            rc=1
        fi
    done
    if [ -z "$found" ]; then
        echo "sw5100-remoteproc-start: no remoteproc named *$want" >&2
        rc=1
    fi
done
exit $rc
