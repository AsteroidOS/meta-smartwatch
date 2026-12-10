#!/bin/sh
# Drop /run/android-hal-ready once the Android container's HALs are actually
# binder-ready, so HAL clients (the launcher's libhybris compositor via the
# launcher precondition, and bluebinder) don't race HAL registration.
#
# The trap: init.svc.<hal>=running flips the moment Android init exec()s the HAL
# process -- up to ~a second before its binder service is registered with
# hwservicemanager and actually serviceable. Boot-to-boot jitter in that gap
# means clients that connect on the property edge (bluebinder_wait.sh polls
# exactly that property; lipstick's libhybris getService()s the composer) win
# the race ~half the time and crash/stall the HAL the other half -- the bimodal
# fast/slow boot. lshal only lists a HAL once it is registered with
# hwservicemanager, so it is the real "serviceable now" signal.
#
# This barrier also restores the settle time the old design got for free by
# starting the compositor late: we hold the UI until the HALs are up (or a
# deadline), instead of letting it race a half-initialised container.
#
# What is waited for is SW5100_ANDROID_READY_HALS in /etc/default/sw5100, all
# entries of which must hold:
#   hidl:<lshal name>   the HIDL HAL is registered with hwservicemanager
#   proc:<argv0>        a process whose argv[0] starts with <argv0> runs (an
#                       AIDL HAL that lshal does not list)
#   prop:<name>=<value> the container property has that value
# SW5100_ANDROID_READY_TIMEOUT caps the wait in seconds; never block the UI
# forever.
#
# Then sys.boot_completed is set in the container, as system_server does on
# stock once the framework is up; these containers have no system_server. The
# vendor init scripts key their post-boot work on it (kernel and post-boot
# tuning, lmkd, thermal, adsp watchdog).
. /etc/default/sw5100
FLAG=/run/android-hal-ready
# The cap is measured on uptime: the wall clock is stepped forward early in
# boot, often by more than the whole cap.
uptime_s() { cut -d. -f1 /proc/uptime; }
DEADLINE=$(( $(uptime_s) + ${SW5100_ANDROID_READY_TIMEOUT:-35} ))

# A process whose argv[0] starts with $1. Read from /proc/PID/cmdline (world
# readable, unlike /proc/PID/exe), anchored so that no command line merely
# containing the path matches. cmdline has no trailing newline, so read
# returns non-zero at EOF even after filling the variable.
proc_running() {
    for f in /proc/[0-9]*/cmdline; do
        # A process can exit between the glob and the read.
        argv=
        { read -r argv < "$f"; } 2>/dev/null
        case "$argv" in
            "$1"*) return 0 ;;
        esac
    done
    return 1
}

hal_ready() {
    pid=$(lxc-info -n android -p 2>/dev/null | awk '{print $2}')
    [ -n "$pid" ] || return 1
    hal=
    for entry in $SW5100_ANDROID_READY_HALS; do
        case "$entry" in
            hidl:*)
                # lshal can BLOCK on an unresponsive HAL, so bound each probe
                # with timeout; and it exits non-zero (72) even on success, so
                # gate on the greps, not $?.
                [ -n "$hal" ] || hal=$(timeout 5 nsenter -t "$pid" -m -p -- /system/bin/lshal 2>/dev/null)
                echo "$hal" | grep -qF "${entry#hidl:}" || return 1 ;;
            proc:*)
                proc_running "${entry#proc:}" || return 1 ;;
            prop:*)
                kv=${entry#prop:}
                [ "$(timeout 5 nsenter -t "$pid" -m -p -- /system/bin/getprop "${kv%%=*}" 2>/dev/null)" = "${kv#*=}" ] || return 1 ;;
            *) echo "android-hal-ready: unknown entry '$entry', ignored" >&2 ;;
        esac
    done
    return 0
}

boot_completed() {
    pid=$(lxc-info -n android -p 2>/dev/null | awk '{print $2}')
    if [ -n "$pid" ] && nsenter -t "$pid" -m -p -- /system/bin/setprop sys.boot_completed 1; then
        echo "android-hal-ready: sys.boot_completed set"
    else
        echo "android-hal-ready: could not set sys.boot_completed" >&2
    fi
}

while [ "$(uptime_s)" -lt "$DEADLINE" ]; do
    if hal_ready; then
        echo "android-hal-ready: registered: $SW5100_ANDROID_READY_HALS"
        : > "$FLAG"
        boot_completed
        exit 0
    fi
    sleep 1
done

echo "android-hal-ready: deadline reached before HALs registered; releasing UI anyway" >&2
: > "$FLAG"
boot_completed
exit 0
