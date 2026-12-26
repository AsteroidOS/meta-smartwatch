#!/bin/sh
# LXC mount hook: ensure /dev/{binder,hwbinder,vndbinder} resolve inside
# the container. The host bind-mounts /dev/binderfs into the container
# via lxc.mount.entry; this hook creates the per-node symlinks Android
# expects -- servicemanager, vndservicemanager and hwservicemanager all
# open these by name and init crash-loops with "cannot open /dev/binder"
# without them.
DEV="${LXC_ROOTFS_MOUNT}/dev"
mkdir -p "$DEV"
for node in binder hwbinder vndbinder; do
    ln -sf "binderfs/$node" "$DEV/$node" 2>/dev/null || true
done

# A container image with flattened APEXes keeps them in /apex, but Android
# init mounts a tmpfs over /apex for apexd to fill, which nothing does here,
# and every binary exec'd after that loses its linker. This hook runs before
# init, so a bind of /apex to the unused /postinstall survives; the start
# script's init.rc patch rebinds it over /apex once init's tmpfs is in place.
# The start script leaves /run/lxc-android-flattened-apex for such an image.
if [ -e /run/lxc-android-flattened-apex ] && [ -d "${LXC_ROOTFS_MOUNT}/postinstall" ]; then
    mount --bind "${LXC_ROOTFS_MOUNT}/apex" "${LXC_ROOTFS_MOUNT}/postinstall" 2>/dev/null \
        && echo "lxc-android: stashed /apex at /postinstall"
fi
