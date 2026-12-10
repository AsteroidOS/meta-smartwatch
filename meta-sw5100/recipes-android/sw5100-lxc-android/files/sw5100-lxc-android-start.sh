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
#   pre-start.d/*.sh      device hooks, run in order just before lxc-start;
#                         a failing hook is logged, not fatal
# Every step skips targets that are already mount points, so a restart of the
# container keeps what the first start set up.
#
# Two kinds of container image are handled, detected from the image itself:
# - a Halium image with its APEXes under /system/apex (bound into /apex here,
#   apexd mounts the rest);
# - an image with flattened APEXes already in /apex and no apexd. Its linker
#   config is generated here, and init.rc is patched to keep /apex across
#   init's own /apex tmpfs mounts and to skip what blocks a HAL-only
#   container. SW5100_ANDROID_FLATTENED_APEX=1/0 overrides the detection.
# With selinuxfs available (an SELinux kernel), the image's split policy is
# compiled and loaded before the container starts; SW5100_ANDROID_SELINUX_POLICY
# =1/0 overrides that detection.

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
mkdir -p /dev/__properties__ /dev/socket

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

# Image kind, detected after the cleanup above: a previous run's /apex binds
# would look like a flattened image.
FLATTENED_APEX=${SW5100_ANDROID_FLATTENED_APEX:-auto}
if [ "$FLATTENED_APEX" = auto ]; then
    FLATTENED_APEX=0
    [ -x "$ROOTFS/apex/com.android.runtime/bin/linker" ] && FLATTENED_APEX=1
fi
SELINUX_POLICY=${SW5100_ANDROID_SELINUX_POLICY:-auto}
if [ "$SELINUX_POLICY" = auto ]; then
    SELINUX_POLICY=0
    grep -qw selinuxfs /proc/filesystems 2>/dev/null && SELINUX_POLICY=1
fi
echo "lxc-android: flattened apex=$FLATTENED_APEX selinux policy=$SELINUX_POLICY"
# Read by the mount hook (mount-binder.sh).
if [ "$FLATTENED_APEX" = 1 ]; then
    : > /run/lxc-android-flattened-apex
else
    rm -f /run/lxc-android-flattened-apex
fi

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

# Flattened image: /linkerconfig must be writable (init writes bootstrap stubs
# there and the real ld.config.txt is generated into it), and the config is
# generated now. linkerconfig is normally driven by apexd, which never runs
# here (with flattened apexes it hangs and its reboot_on_failure kills the
# container). Without a config, binaries fail with status 127 and vendor HALs
# with "cannot execv", although the files exist.
if [ "$FLATTENED_APEX" = 1 ]; then
    if ! mountpoint -q "$ROOTFS/linkerconfig"; then
        mount -t tmpfs -o rw,mode=0755,size=8M android_linkerconfig "$ROOTFS/linkerconfig" \
            && echo "lxc-android: mounted tmpfs /linkerconfig"
    fi
    if [ -x "$ROOTFS/apex/com.android.runtime/bin/linkerconfig" ]; then
        mount -t proc proc "$ROOTFS/proc" 2>/dev/null
        mount --rbind /dev "$ROOTFS/dev" 2>/dev/null; mount --make-rslave "$ROOTFS/dev" 2>/dev/null
        mount --rbind /sys "$ROOTFS/sys" 2>/dev/null; mount --make-rslave "$ROOTFS/sys" 2>/dev/null
        chroot "$ROOTFS" /apex/com.android.runtime/bin/linkerconfig --target /linkerconfig 2>&1 \
            | grep -viE "^linker: |^WARNING: linker" | head -3
        umount -R "$ROOTFS/sys" 2>/dev/null; umount -R "$ROOTFS/dev" 2>/dev/null; umount "$ROOTFS/proc" 2>/dev/null
        echo "lxc-android: linkerconfig -> $(ls "$ROOTFS/linkerconfig" 2>/dev/null | tr '\n' ' ')"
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
# mounts the rest inside the container), matching UBPorts. A flattened image
# has them in /apex already; a tmpfs over it would hide the linker.
if [ "$FLATTENED_APEX" = 1 ]; then
    echo "lxc-android: /apex populated in the image, leaving it alone"
elif ! mountpoint -q $ROOTFS/apex; then
    mount -t tmpfs -o mode=755 android_apex $ROOTFS/apex
fi
if [ "$FLATTENED_APEX" != 1 ]; then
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
fi

# SELinux: mount selinuxfs and load a policy. `/init second_stage` skips
# first-stage init, which normally does both. Without selinuxfs init cannot set
# any property and stalls at 2 processes; with selinuxfs but no policy it blocks
# at wait_for_coldboot_done. androidboot.selinux=permissive on the kernel
# command line keeps denials logged, not enforced.
setup_selinux() {
    if ! mountpoint -q /sys/fs/selinux 2>/dev/null; then
        mkdir -p /sys/fs/selinux 2>/dev/null
        if mount -t selinuxfs selinuxfs /sys/fs/selinux 2>/dev/null; then
            echo "lxc-android: mounted selinuxfs"
        else
            echo "lxc-android: WARNING selinuxfs mount failed" >&2
            return 0
        fi
    fi

    # Already loaded (a container restart)? Reloading would re-label the
    # running host for no gain.
    if [ -s /sys/fs/selinux/policy ] 2>/dev/null; then
        echo "lxc-android: SELinux policy already loaded ($(wc -c < /sys/fs/selinux/policy) bytes)"
        return 0
    fi

    # Compile exactly the pieces selinux_setup would. The mapping file must match
    # the vendor's expected platform version, which vendor states itself.
    vers=$(tr -d '[:space:]' < "$ROOTFS/vendor/etc/selinux/plat_sepolicy_vers.txt" 2>/dev/null || true)
    if [ -z "$vers" ]; then
        echo "lxc-android: WARNING no plat_sepolicy_vers.txt, skipping policy" >&2
        return 0
    fi

    set -- "$ROOTFS/system/etc/selinux/plat_sepolicy.cil" \
           "$ROOTFS/system/etc/selinux/mapping/$vers.cil" \
           "$ROOTFS/system_ext/etc/selinux/system_ext_sepolicy.cil" \
           "$ROOTFS/system_ext/etc/selinux/mapping/$vers.cil" \
           "$ROOTFS/product/etc/selinux/product_sepolicy.cil" \
           "$ROOTFS/product/etc/selinux/mapping/$vers.cil" \
           "$ROOTFS/vendor/etc/selinux/plat_pub_versioned.cil" \
           "$ROOTFS/vendor/etc/selinux/vendor_sepolicy.cil"
    for f in "$@"; do
        if [ ! -f "$f" ]; then
            echo "lxc-android: WARNING missing policy piece $f, skipping" >&2
            return 0
        fi
    done

    out=/run/lxc-android-sepolicy.bin
    if ! "$ROOTFS/system/bin/secilc" -m -M true -G -N -c 30 "$@" -o "$out" -f /dev/null 2>/dev/null; then
        echo "lxc-android: WARNING secilc failed, container will stall in init" >&2
        return 0
    fi

    # Must be a single write(): selinuxfs 'load' takes the policy in one go, and
    # cat's 128K chunks fail silently.
    sz=$(wc -c < "$out")
    if dd if="$out" of=/sys/fs/selinux/load bs="$sz" count=1 2>/dev/null; then
        echo "lxc-android: SELinux policy loaded ($sz bytes, enforce=$(cat /sys/fs/selinux/enforce 2>/dev/null))"
    else
        echo "lxc-android: WARNING policy load failed" >&2
    fi
    rm -f "$out"
}
if [ "$SELINUX_POLICY" = 1 ]; then
    setup_selinux
fi

# Device hooks. After the SELinux step, so a hook can mount with a context=,
# and before lxc-start, so Android init sees what they set up.
if [ -d "$DATA/pre-start.d" ]; then
    for hook in "$DATA"/pre-start.d/*.sh; do
        [ -f "$hook" ] || continue
        if sh "$hook"; then
            echo "lxc-android: ran pre-start.d/${hook##*/}"
        else
            echo "lxc-android: WARNING pre-start.d/${hook##*/} failed" >&2
        fi
    done
fi

# Flattened image: patch init.rc to restore /apex. The mount hook stashes the
# image's /apex at /postinstall before init starts, and init mounts a tmpfs over
# /apex several times. The rebind must use init's own `mount` builtin: every
# mount binary in the container needs /apex/.../linker, which is what is
# missing. The base is the mounted image's init.rc, so its existing edits stay.
APEX_STASH=/postinstall
INIT_RC="$ROOTFS/system/etc/init/hw/init.rc"
if [ "$FLATTENED_APEX" = 1 ] && [ -d "$ROOTFS$APEX_STASH" ] && [ -f "$INIT_RC" ] \
        && ! mountpoint -q "$INIT_RC"; then
    _irc=/run/lxc-android-init.rc
    awk -v stash="$APEX_STASH" '
        # Rules that rewrite $0 must come before the print rule below.
        #
        # Keep init from mounting its own binderfs. The host binderfs is bound
        # in, and binder contexts do not span instances, so a second mount would
        # cut libhybris off from the container composer.
        /^[[:space:]]*mount binder binder \/dev\/binderfs/ {
            $0 = "    # LXC-ANDROID: host binderfs bound in instead -- " $0
        }
        # installkey enables FBE on /data, which fails on tmpfs, and init then
        # reboots the container (enablefilecrypto_failed).
        /^[[:space:]]*installkey \/data[[:space:]]*$/ {
            $0 = "    # LXC-ANDROID: no FBE on a tmpfs /data -- " $0
        }
        # Without an FBE key every encryption=Require mkdir fails and init reboots;
        # DeleteIfNecessary even deletes the directory. Downgrade them to None so the
        # directories are still created with the right owner and mode.
        /^[[:space:]]*mkdir .*encryption=(Require|Attempt|DeleteIfNecessary)/ {
            sub(/encryption=(Require|Attempt|DeleteIfNecessary)/, "encryption=None")
        }
        # The rules below drop waits and blocking execs that never return in a
        # HAL-only container (tmpfs /data, flattened apexes, no apexd, no A/B
        # update). Each one parks init before class_start hal.
        #
        # update_verifier: blocks in pipe_read; there is no update to verify.
        /^[[:space:]]*exec_start update_verifier/ {
            $0 = "    # LXC-ANDROID: no A/B update to verify here -- " $0
        }
        # apexd execs such as apexd-snapshotde: apexd never runs here.
        /^[[:space:]]*exec_start apexd/ {
            $0 = "    # LXC-ANDROID: apexes are flattened, apexd never runs -- " $0
        }
        # start zygote: no framework in a HAL-only container. An explicit start
        # overrides `disabled`.
        /^[[:space:]]*start zygote(_secondary)?[[:space:]]*$/ {
            $0 = "    # LXC-ANDROID: no framework in a HAL-only container -- " $0
        }
        # init_user0 is a builtin, but it calls vold and hangs the same way.
        /^[[:space:]]*init_user0[[:space:]]*$/ {
            $0 = "    # LXC-ANDROID: no real user0 on a tmpfs /data -- " $0
        }
        # Every exec of vdc is a waiting call into vold (checkpoint markBootAttempt,
        # keymaster earlyBootEnded, ...) and hangs.
        /^[[:space:]]*exec .*\/system\/bin\/vdc / {
            $0 = "    # LXC-ANDROID: vold lifecycle is meaningless on tmpfs /data -- " $0
        }
        # apexd.status is never set because apexd never runs. Dropping the wait
        # beats setting it early: something rewrites it after a manual setprop.
        /^[[:space:]]*wait_for_prop apexd\.status activated[[:space:]]*$/ {
            $0 = "    # LXC-ANDROID: apexes are flattened, apexd never runs -- " $0
        }
        { print }
        # Rebind the stash over /apex at the start of each early stage.
        /^on (early-init|init|late-init|post-fs|post-fs-data)$/ {
            print "    # LXC-ANDROID: restore flattened /apex hidden by init'"'"'s tmpfs"
            print "    mount none " stash " /apex bind rec"
        }
        # Start lxc-android-apexfix from the existing post-fs-data block; an
        # appended `on post-fs-data` section was seen not to fire.
        /^on post-fs-data$/ {
            print "    write /dev/kmsg LXC-ANDROID-apexfix"
            print "    start lxc-android-apexfix"
        }
        # Generate the linker config at early-init. Stock runs the full
        # perform_apex_config only in post-fs-data and relies on first-stage apexd.
        # Without a config keystore2 cannot link (libandroidicu.so lives in
        # com.android.i18n), vold retries forever in late-fs, and init never reaches
        # post-fs-data to generate it: a deadlock.
        /^on early-init$/ {
            print "    exec - root root -- /apex/com.android.runtime/bin/linkerconfig --target /linkerconfig"
        }
        # perform_apex_config, both forms, mounts a fresh tmpfs over /apex: rebind
        # and regenerate the linker config right after each.
        /^[[:space:]]*perform_apex_config --bootstrap[[:space:]]*$/ {
            print "    # LXC-ANDROID: restore flattened /apex hidden by init'"'"'s tmpfs"
            print "    mount none " stash " /apex bind rec"
            print "    exec - root root -- /apex/com.android.runtime/bin/linkerconfig --target /linkerconfig"
        }
        /^[[:space:]]*perform_apex_config[[:space:]]*$/ {
            print "    # LXC-ANDROID: restore flattened /apex hidden by init'"'"'s tmpfs"
            print "    mount none " stash " /apex bind rec"
            print "    exec - root root -- /apex/com.android.runtime/bin/linkerconfig --target /linkerconfig"
        }
        # init switches mount namespace mid-boot, discarding the `on <stage>`
        # rebinds made in the bootstrap namespace. A service is forked into the
        # current namespace, so its bind survives. toybox runs through
        # /system/bin/bootstrap/linker because /apex is empty at that point.
        # No "restore flattened" marker here: the guard below expects exactly 7.
        END {
            print ""
            print "service lxc-android-apexfix /system/bin/bootstrap/linker /system/bin/toybox mount -o bind " stash " /apex"
            print "    class core"
            print "    user root"
            print "    group root"
            print "    oneshot"
            # init rejects the bootstrap linker label for a service exec. That is an
            # init-side check, so permissive does not help; seclabel bypasses it.
            print "    seclabel u:r:su:s0"
            print ""
            print "on post-fs-data"
            print "    write /dev/kmsg LXC-ANDROID-apexfix"
            print "    start lxc-android-apexfix"
        }' "$INIT_RC" > "$_irc"
    if [ "$(grep -c 'LXC-ANDROID: restore flattened' "$_irc")" = 7 ]; then
        mount --bind "$_irc" "$INIT_RC" \
            && echo "lxc-android: init.rc patched to rebind /apex from $APEX_STASH"
    else
        echo "lxc-android: WARNING init.rc apex rebind injection failed, not binding" >&2
    fi
fi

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
