#!/bin/sh
# Set up the host-side mounts for the Halium-13 Android LXC container, then launch
# it. Mirrors UBPorts's start-android-container on the same hardware.
#
# Device data: the SW5100_ANDROID_* settings in /etc/default/sw5100 and the
# files in /usr/share/sw5100-lxc-android/ (one entry per line, lines starting
# with # are comments):
#   mask-rc.list          path globs under the container root; each match is
#                         replaced by an empty file
#   disable-services.list init service names; their "service" stanzas are
#                         removed from every rc file that declares them
#   delete-lines.list     <path glob>|<ERE>: matching lines are deleted
#   props.list            <path>|<key>=<value>: the key's line is replaced,
#                         or appended if the file has none
#   overlay/<path>        whole files bound over <path> in the container root
# Every step skips targets that are already mount points, so a restart of the
# container keeps what the first start set up.

# Redirect stdout+stderr to /var/log/lxc-android.log on the loop
# rootfs ext4 -- journald silently drops this service's output for reasons
# we haven't pinned down, and a file in the rootfs's persistent ext4 gives
# a guaranteed channel pullable from the ramdisk via /loop/...
exec >/var/log/lxc-android.log 2>&1

echo "lxc-android: =================== boot start ==================="
date 2>&1 || true

set -e

ROOTFS=/var/lib/lxc/android/rootfs

. /etc/default/sw5100
DATA=/usr/share/sw5100-lxc-android

# Container root stays read-only. Do NOT overlay it (or /vendor): an overlayfs in
# the container mount tree makes Android-13 init SIGSEGV in early second stage.
# init tolerates the ro root (its "Read-only file system" warnings are non-fatal).
if ! mountpoint -q $ROOTFS; then
    echo "lxc-android: $ROOTFS not mounted, aborting" >&2
    exit 1
fi

# Wipe the host-shared property area before each start: /dev/__properties__ is
# bind-mounted from the host and persists across runs; init (the property writer)
# SIGSEGVs if it re-mmaps a stale area left by a previous run.
rm -rf /dev/__properties__/* 2>/dev/null

# Clean ephemeral mounts left over from a previous container run. /apex, /data
# and /mnt are tmpfs we (re)create below, but the rootfs .mount keeps $ROOTFS
# mounted across container restarts, so a prior run's versions persist. A stale
# /apex (apexd's conscrypt/boringssl bind-mounts) makes the FIPS self-test fail
# -> `reboot,boringssl-self-check-failed` -> container reboot loop (only on a
# restart; a fresh boot has no prior state). Unmount them so the blocks below
# recreate them fresh -- same rationale as the property wipe above.
for _m in apex data mnt; do
    umount -R "$ROOTFS/$_m" 2>/dev/null || umount -l "$ROOTFS/$_m" 2>/dev/null || true
done

# Mount binderfs on the host (Android-13 IPC). bind into container via
# the lxc config's `lxc.mount.entry = /dev/binderfs dev/binderfs ...`.
mkdir -p /dev/binderfs
if ! mountpoint -q /dev/binderfs; then
    if mount -t binder binder /dev/binderfs 2>/dev/null; then
        echo "lxc-android: mounted binderfs"
    else
        echo "lxc-android: binderfs mount failed" >&2
    fi
fi

# Expose the binder nodes to the HOST too. The container gets /dev/{binder,
# hwbinder,vndbinder} via mount-binder.sh, but the host Qt/lipstick compositor
# (libhybris) also opens /dev/hwbinder to reach the container's HALs (gralloc
# allocator + composer over hwbinder). Without these host symlinks getService
# fails and the compositor never gets the HWC. Mirrors UBPorts's
# `ln -s /dev/binderfs/*binder /dev` on the host.
for _b in binder hwbinder vndbinder; do
    if [ -e "/dev/binderfs/$_b" ]; then
        ln -sf "/dev/binderfs/$_b" "/dev/$_b" 2>/dev/null || true
    fi
done

# A power-on caused by the charger (the puck after a battery death, or
# docking a powered-off watch) is an off-mode-charging boot: the bootloader
# sets androidboot.mode=charger in the bootconfig. Android init then fires
# "on charger" instead of late-init and starts nothing but the charger
# class, so no composer, sensors or audio HAL ever registers and the modem
# crash-loops: the launcher waits forever on the splash logo. We have no
# charging UI to show, so always boot normally. Hand the container a copy
# of /proc/bootconfig with the mode forced to normal (bind-mounted over
# proc/bootconfig by the LXC config).
BOOTCONFIG_OVERLAY=/run/lxc-android-bootconfig
if [ -f /proc/bootconfig ]; then
    sed -e 's/^androidboot\.mode = "charger"$/androidboot.mode = "normal"/' \
        /proc/bootconfig > "$BOOTCONFIG_OVERLAY"
    chmod 0644 "$BOOTCONFIG_OVERLAY"
    if grep -q '^androidboot\.mode = "charger"$' /proc/bootconfig; then
        echo "lxc-android: charger-mode boot, forcing androidboot.mode=normal"
    fi
fi

# Bind-mount the stock Android partitions listed in
# SW5100_ANDROID_BIND_PARTITIONS INTO the container so Android sees the
# device-specific HALs. Note: NEVER bind /android/system over $ROOTFS/system --
# the rootfs.img already has a working /system (Halium-13 build); the stock
# /system has a different layout that would break init.
for name in $SW5100_ANDROID_BIND_PARTITIONS; do
    src=/android/$name
    dst="$ROOTFS/$name"
    if mountpoint -q "$dst"; then
        continue
    fi
    if [ ! -d "$dst" ]; then
        continue
    fi
    mount --bind "$src" "$dst"
    mount -o remount,ro,bind "$dst"
    echo "lxc-android: bound $src -> $dst"
done

# Print a list file without comments and blank lines.
list() {
    [ -f "$DATA/$1" ] || return 0
    sed -e '/^[[:space:]]*#/d' -e '/^[[:space:]]*$/d' "$DATA/$1"
}

# Whole-file replacements from overlay/.
if [ -d "$DATA/overlay" ]; then
    for src in $(cd "$DATA/overlay" && find . -type f | sed 's|^\./||' | sort); do
        dst="$ROOTFS/$src"
        if [ ! -f "$dst" ]; then
            echo "lxc-android: $src missing, skip overlay"
            continue
        fi
        mountpoint -q "$dst" && continue
        if mount --bind "$DATA/overlay/$src" "$dst"; then
            echo "lxc-android: overlaid $src"
        fi
    done
fi

# Empty files in place of the rc files in mask-rc.list.
: > /run/lxc-android-empty.rc
_n=0
while read -r pattern; do
    [ -n "$pattern" ] || continue
    for f in $ROOTFS/$pattern; do
        [ -f "$f" ] || continue
        mountpoint -q "$f" && continue
        if mount --bind /run/lxc-android-empty.rc "$f"; then
            echo "lxc-android: masked ${f#$ROOTFS/}"
            _n=$((_n + 1))
        fi
    done
done <<EOF
$(list mask-rc.list)
EOF
echo "lxc-android: masked $_n rc files"

# Edited copies: service stanzas from disable-services.list, lines from
# delete-lines.list and keys from props.list. Each file gets one copy with
# all its edits.
SERVICES=$(list disable-services.list | tr '\n' ' ')
EDITS=/run/lxc-android-edits
mkdir -p "$EDITS"

edit_targets() {
    if [ -n "$SERVICES" ]; then
        for f in "$ROOTFS"/system/etc/init/*.rc "$ROOTFS"/system/etc/init/hw/*.rc \
                 "$ROOTFS"/system_ext/etc/init/*.rc "$ROOTFS"/system_ext/etc/init/hw/*.rc \
                 "$ROOTFS"/vendor/etc/init/*.rc "$ROOTFS"/vendor/etc/init/hw/*.rc; do
            [ -f "$f" ] || continue
            mountpoint -q "$f" && continue
            if awk -v names="$SERVICES" '
                BEGIN { n = split(names, a, " "); for (i = 1; i <= n; i++) s[a[i]] = 1 }
                $1 == "service" && ($2 in s) { found = 1; exit }
                END { exit !found }' "$f"; then
                echo "${f#$ROOTFS/}"
            fi
        done
    fi
    list delete-lines.list | while IFS='|' read -r glob re; do
        for f in $ROOTFS/$glob; do
            if [ -f "$f" ]; then echo "${f#$ROOTFS/}"; fi
        done
    done
    list props.list | while IFS='|' read -r path kv; do
        if [ -f "$ROOTFS/$path" ]; then echo "$path"; fi
    done
}

for rel in $(edit_targets | sort -u); do
    f="$ROOTFS/$rel"
    mountpoint -q "$f" && continue
    copy="$EDITS/$(echo "$rel" | tr / _)"
    cp "$f" "$copy.tmp"
    if [ -n "$SERVICES" ]; then
        awk -v names="$SERVICES" '
            BEGIN { n = split(names, a, " "); for (i = 1; i <= n; i++) s[a[i]] = 1 }
            $1 == "service" && ($2 in s) { skip = 1; next }
            skip && /^[ \t]/ { next }
            skip { skip = 0 }
            { print }
        ' "$copy.tmp" > "$copy.new"
        mv "$copy.new" "$copy.tmp"
    fi
    while IFS='|' read -r glob re; do
        [ -n "$glob" ] || continue
        case "$rel" in
            $glob)
                rc=0
                grep -v -E -e "$re" "$copy.tmp" > "$copy.new" || rc=$?
                if [ "$rc" -gt 1 ]; then
                    echo "lxc-android: bad pattern '$re' for $rel, skipped" >&2
                    rm -f "$copy.new"
                else
                    mv "$copy.new" "$copy.tmp"
                fi
                ;;
        esac
    done <<EOF
$(list delete-lines.list)
EOF
    while IFS='|' read -r path kv; do
        [ "$path" = "$rel" ] || continue
        awk -v key="${kv%%=*}" -v kv="$kv" '
            index($0, key "=") == 1 { print kv; found = 1; next }
            { print }
            END { if (!found) print kv }
        ' "$copy.tmp" > "$copy.new"
        mv "$copy.new" "$copy.tmp"
    done <<EOF
$(list props.list)
EOF
    mv "$copy.tmp" "$copy"
    # Keep the mode of the original: the edited files include vendor scripts
    # that init runs.
    chmod "$(stat -c %a "$f")" "$copy"
    if mount --bind "$copy" "$f"; then
        echo "lxc-android: edited $rel"
    fi
done

# Dump g1 state BEFORE container starts so we can compare against what
# aurora-udc-bind sees later. init_gfs.service should have created g1 with
# ffs.adb; this lets us know whether anything is touching it before LXC.
echo "lxc-android: /config/usb_gadget state BEFORE container start:"
for g in /config/usb_gadget/*; do
    [ -d "$g" ] || continue
    echo "  $g UDC=$(cat "$g/UDC" 2>/dev/null)"
    [ -d "$g/functions" ] && echo "    functions: $(ls "$g/functions" 2>/dev/null | tr '\n' ' ')"
    for c in "$g"/configs/*; do
        [ -d "$c" ] || continue
        echo "    config $(basename "$c"): $(ls "$c" 2>/dev/null | tr '\n' ' ')"
    done
done

# With sw5100-dm-super installed, fstab mounts system_dlkm and metadata into
# the container root and the modem partition at /android/vendor/firmware_mnt;
# otherwise the three mounts below do.
if [ ! -e /etc/default/sw5100-dm-super ]; then

# system_dlkm (kernel modules for the Android container) -- UBPorts
# mounts /dev/mapper/system_dlkm_b at $ROOTFS/system_dlkm. The
# dm device is created by aurora-vendor-mount.service.
if [ -b /dev/mapper/system_dlkm_b ] && [ -d $ROOTFS/system_dlkm ]; then
    if ! mountpoint -q $ROOTFS/system_dlkm; then
        mount -o ro /dev/mapper/system_dlkm_b $ROOTFS/system_dlkm 2>/dev/null && \
            echo "lxc-android: mounted /system_dlkm"
    fi
fi

# /metadata partition (Android-style)
if [ -b /dev/mmcblk0p54 ] && [ -d $ROOTFS/metadata ]; then
    if ! mountpoint -q $ROOTFS/metadata; then
        mount -o noatime,nosuid,nodev,discard /dev/mmcblk0p54 $ROOTFS/metadata && \
            echo "lxc-android: mounted /metadata"
    fi
fi

# Vendor firmware (vfat partition at p44, mounted INSIDE vendor)
if [ -b /dev/mmcblk0p44 ] && [ -d $ROOTFS/vendor/firmware_mnt ]; then
    if ! mountpoint -q $ROOTFS/vendor/firmware_mnt; then
        mount -t vfat -o ro,uid=1000,gid=1000,fmask=0337,dmask=0227 \
            /dev/mmcblk0p44 $ROOTFS/vendor/firmware_mnt 2>/dev/null && \
            echo "lxc-android: mounted vendor firmware_mnt"
    fi
fi

fi

# /data: vold/init_user0 need a writable fs here. tmpfs is ephemeral but
# fine for Halium-style use (HALs only, no persistent app data); keeps
# image headroom small and avoids needing mkfs. system:system 0771 to
# match Android's /data layout. A persistent /data on the userdata
# partition can replace this when needed.
if [ -d "$ROOTFS/data" ] && ! mountpoint -q "$ROOTFS/data"; then
    if mount -t tmpfs -o rw,nosuid,nodev,mode=0771,size=$SW5100_ANDROID_DATA_SIZE android_data "$ROOTFS/data"; then
        chown 1000:1000 "$ROOTFS/data" 2>/dev/null
        echo "lxc-android: mounted tmpfs /data ($SW5100_ANDROID_DATA_SIZE)"
    else
        echo "lxc-android: WARNING /data tmpfs mount failed -> init_user0 will fail" >&2
    fi
fi

# /mnt tmpfs + bind /persist into /mnt/vendor/persist
if ! mountpoint -q $ROOTFS/mnt; then
    mount -t tmpfs android_mnt $ROOTFS/mnt
    mkdir -p $ROOTFS/mnt/vendor/persist
fi
if mountpoint -q /persist && ! mountpoint -q $ROOTFS/mnt/vendor/persist; then
    mount --bind /persist $ROOTFS/mnt/vendor/persist
    echo "lxc-android: bound /persist -> $ROOTFS/mnt/vendor/persist"
fi

# /apex: bind the flattened runtime/art/i18n apexes baked into the rootfs (apexd
# mounts the rest inside the container), matching UBPorts.
if ! mountpoint -q $ROOTFS/apex; then
    mount -t tmpfs -o mode=755 android_apex $ROOTFS/apex
fi
for apex in com.android.runtime com.android.art com.android.i18n; do
    dst=$ROOTFS/apex/$apex
    if mountpoint -q "$dst"; then
        continue
    fi
    # Halium may ship the apex as a bare dir or with a .release/.debug
    # suffix; pick whichever exists (matches UBPorts mount-android-partitions).
    for suffix in .release .debug ""; do
        src=$ROOTFS/system/apex/$apex$suffix
        if [ -d "$src" ]; then
            mkdir -p "$dst"
            mount --bind "$src" "$dst"
            mount -o remount,ro,bind "$dst"
            echo "lxc-android: bound $apex (from $(basename "$src"))"
            break
        fi
    done
done

# Launch second-stage init directly (env -i + PATH + INIT_STARTED_AT), as UBPorts
# does. A bare `/init` runs FirstStageMain inside the container -- wrong here (the
# host did first-stage's job) and its second-stage re-exec SIGSEGVs.
api_level=$(sed -n 's/^ro.build.version.sdk=//p' $ROOTFS/system/build.prop)
if [ "${api_level:-0}" -le 28 ]; then
    echo "lxc-android: WARNING unexpected api_level='$api_level' (expected >=29 for second_stage launch)" >&2
fi

echo "lxc-android: starting lxc container 'android' (api ${api_level:-?})..."
exec /usr/bin/lxc-start -n android -F -P /var/lib/lxc -- \
    /system/bin/env -i \
        PATH=/product/bin:/apex/com.android.runtime/bin:/apex/com.android.art/bin:/sbin:/system/sbin:/system_ext/bin:/system/bin:/system/xbin:/odm/bin:/vendor/bin:/vendor/xbin \
        INIT_STARTED_AT=0 \
        /init second_stage
