#!/bin/sh
# Host-side preparation of the container rootfs before lxc-android.service
# launches Android. Runs as ExecStartPre, so the loop-mounted rootfs
# (var-lib-lxc-android-rootfs.mount) and /android/vendor (dace-vendor-mount)
# already exist. Every step skips a target that is already a mount point, so a
# container restart keeps what the first start set up.
set -u

ROOTFS=/var/lib/lxc/android/rootfs
. /etc/default/sw5100

# ── BT firmware (WCN3988) where the vendor HAL looks for it ────────────────
# The Qualcomm HAL opens /dev/ttyHS0, powers the chip and requests the firmware
# through the standard Android paths (/vendor/firmware, /bt_firmware/image,
# /etc/firmware). dace-bt-firmware leaves it in the host's /lib/firmware/qca,
# which none of them look at, so it is staged in a directory that holds the
# stock contents of /vendor/firmware plus the BT files.
# Which family is needed depends on the SOC the HAL picks, which it derives from
# the compatible of the BT node in the DT (see dace-boot-images.bb):
#   - soc=slate (stock, qcom,qcc5100) -> slbtfw20.mbn + slnv20.bin (sl*);
#     without them the chip answers Get Version but never receives the patch
#     and the HAL dies with 'Controller Init failed'.
#   - soc=cherokee (btattach/btqca path) -> apbtfw11.tlv + apnv11.bin (ap*).
# Both families are staged; they are ~320 KB in total.
# The container's /vendor is a bind clone of the vendor mount and a clone does
# not carry submounts, so mounting the staging dir on $ROOTFS/vendor/firmware
# from here lands outside the container. The image's container config carries an
# lxc.mount.entry for /run/dace-vendor-firmware (see the bbappend), which LXC
# applies on every container start, before Android init launches the HAL.
BTFW_SRC=/lib/firmware/qca
VFW_STAGE=/run/dace-vendor-firmware
VFW_BASE=""
for d in /android/vendor/firmware "$ROOTFS/vendor/firmware"; do
    if [ -d "$d" ] && [ -n "$(ls -A "$d" 2>/dev/null)" ]; then
        VFW_BASE=$d
        break
    fi
done
if [ -d "$BTFW_SRC" ] && [ -n "$VFW_BASE" ]; then
    rm -rf "$VFW_STAGE"
    mkdir -p "$VFW_STAGE"
    cp -a "$VFW_BASE/." "$VFW_STAGE/" 2>/dev/null || true
    n=0
    for f in "$BTFW_SRC"/apbtfw*.tlv "$BTFW_SRC"/apnv*.bin \
             "$BTFW_SRC"/slbtfw*.mbn "$BTFW_SRC"/slbtfw*.tlv \
             "$BTFW_SRC"/slnv*.bin; do
        [ -e "$f" ] || continue
        cp -a "$f" "$VFW_STAGE/" 2>/dev/null && n=$((n + 1))
    done
    echo "dace-lxc-prepare: staged $n BT firmware files for /vendor/firmware"
fi

# ── powerstateservice: give its .rc the missing 'interface' line ───────────
# vendor.qti.hardware.powerstateservice@1.0-service.rc declares the service but
# WITHOUT 'interface', so hwservicemanager cannot map the ctl.interface_start
# that clients emit and the service never starts (init logs "Could not find
# 'vendor.qti.hardware.powerstateservice@1.0::IPowerStateService/default'" every
# ~60s). It is the slate MCU's state peer (TWM/deep sleep through
# /dev/power_state + /dev/slate_com_dev): without it the MCU is left with nobody
# to answer it and the SoC ends in an Oops a few seconds after bringing up the
# link. The .rc is overlaid with the added line so init starts it on its own.
PSS_RC="$ROOTFS/vendor/etc/init/vendor.qti.hardware.powerstateservice@1.0-service.rc"
if [ -f "$PSS_RC" ] && ! mountpoint -q "$PSS_RC"; then
    if grep -qE '^[[:space:]]*interface[[:space:]]' "$PSS_RC"; then
        echo "dace-lxc-prepare: powerstateservice .rc already declares 'interface'"
    else
        awk '{ print } /^service[[:space:]]/ { print "    interface vendor.qti.hardware.powerstateservice@1.0::IPowerStateService default" }' \
            "$PSS_RC" > /run/dace-pss-service.rc 2>/dev/null
        if [ -s /run/dace-pss-service.rc ] && \
                mount --bind /run/dace-pss-service.rc "$PSS_RC"; then
            echo "dace-lxc-prepare: powerstateservice .rc overlaid with 'interface'"
        fi
    fi
fi

# ── WLAN: /data/vendor/wifi/sockets before Android init starts ─────────────
# cnss-daemon (class late_start, init.qcom.rc) binds its user socket there;
# without it it dies with "Fail to bind user socket" and the cnss-genl bridge
# never comes up. Android init does not create it (its post-fs-data does
# `mkdir /data/vendor` with encryption=Require, which fails on the plain tmpfs
# /data used here). The /data tmpfs is mounted from the same settings the
# common start script would use; it then finds it already mounted and skips.
if [ -d "$ROOTFS/data" ] && ! mountpoint -q "$ROOTFS/data"; then
    if mount -t tmpfs -o rw,nosuid,nodev,mode=0771,size="$SW5100_ANDROID_DATA_SIZE" \
            android_data "$ROOTFS/data"; then
        chown 1000:1000 "$ROOTFS/data" 2>/dev/null
        echo "dace-lxc-prepare: mounted tmpfs /data ($SW5100_ANDROID_DATA_SIZE)"
    fi
fi
if mountpoint -q "$ROOTFS/data"; then
    mkdir -p "$ROOTFS/data/vendor/wifi/sockets" \
             "$ROOTFS/data/vendor/wifi/wpa/sockets" 2>/dev/null
    chown 1000:1000 "$ROOTFS/data/vendor" \
                    "$ROOTFS/data/vendor/wifi" \
                    "$ROOTFS/data/vendor/wifi/sockets" 2>/dev/null
    chmod 0771 "$ROOTFS/data/vendor" "$ROOTFS/data/vendor/wifi" 2>/dev/null
    chmod 0770 "$ROOTFS/data/vendor/wifi/sockets" 2>/dev/null
    echo "dace-lxc-prepare: prepared /data/vendor/wifi/sockets (WLAN)"
fi
