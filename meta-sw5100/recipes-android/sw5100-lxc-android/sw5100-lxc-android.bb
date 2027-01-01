SUMMARY = "Halium-13 LXC Android container (bundle + runner)"
DESCRIPTION = "Ships /var/lib/lxc/android/ -- the LXC config + Halium-13 \
android rootfs.img + container hooks -- and the systemd glue that starts \
the container at boot. Inside the container, Google's stock Android-13 \
init brings up hwcomposer, servicemanager, and the vendor HALs that \
libhybris bridges to Qt/lipstick on the host."

LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-3.0-only;md5=c79ff39f19dfec6d293b95dea7b07891"

COMPATIBLE_MACHINE = "sw5100"
PACKAGE_ARCH = "${MACHINE_ARCH}"
INHIBIT_PACKAGE_STRIP = "1"
INSANE_SKIP:${PN} = "already-stripped arch ldflags dev-so file-rdeps"

inherit systemd

# aurora-lxc-android-bundle.tar.gz holds: android-rootfs.img + config +
# mount.sh + pre-start.sh + post-stop.sh + pre-start.d/* + overrides/* as
# Extracted from /var/lib/lxc/android/ on a running UBPorts install.
SRC_URI = "https://dl.dropboxusercontent.com/scl/fi/insvp7s5wp516iv56a4vx/aurora-lxc-android.tar.gz?rlkey=xp4m8ayfwyn12nqae87o3sm3t&dl=1;downloadfilename=aurora-lxc-android-bundle.tar.gz \
           file://mount-binder.sh \
           file://lxc-android.service \
           file://lxc-android-rootfs.mount \
           file://sw5100-lxc-android-start.sh \
           file://android-hal-ready.service \
           file://android-hal-ready-check.sh \
           file://android-hal-ready-wait \
           file://no-kmsg.conf \
           file://bluebinder-sw5100.conf \
           file://defaults/mask-rc.list \
           file://defaults/disable-services.list \
           file://defaults/overlay"
SRC_URI[md5sum] = "145a40e6e863afa6a00be6ad0fa28ea4"
S = "${UNPACKDIR}"

# Container settings, written to /etc/default/sw5100 for the start script and
# the HAL barrier. The machine configuration can override them.
#  SW5100_ANDROID_BIND_PARTITIONS  /android/<partition>s bound read-only into
#                                  the container
#  SW5100_ANDROID_DATA_SIZE        size of the container's /data tmpfs
#  SW5100_ANDROID_READY_HALS       what android-hal-ready.service waits for:
#                                  "hidl:<lshal name>", "proc:<argv0>" and
#                                  "prop:<name>=<value>" entries
#  SW5100_ANDROID_READY_TIMEOUT    the most it waits, in seconds
#  SW5100_ANDROID_RESTART_UNREGISTERED  "<init service>=<AIDL instance>"
#                                  entries: the service is restarted while the
#                                  instance stays unregistered after boot
#  SW5100_ANDROID_FLATTENED_APEX   auto, 1 or 0: the container image keeps
#                                  flattened APEXes in /apex (see the start
#                                  script)
#  SW5100_ANDROID_SELINUX_POLICY   auto, 1 or 0: load the image's SELinux
#                                  policy before the container starts
SW5100_ANDROID_BIND_PARTITIONS ?= "vendor vendor_dlkm"
SW5100_ANDROID_DATA_SIZE ?= "512M"
SW5100_ANDROID_READY_HALS ?= "hidl:IComposer/default hidl:IBluetoothHci/default hidl:IDevicesFactory/default"
SW5100_ANDROID_READY_TIMEOUT ?= "35"
SW5100_ANDROID_RESTART_UNREGISTERED ?= ""
SW5100_ANDROID_FLATTENED_APEX ?= "auto"
SW5100_ANDROID_SELINUX_POLICY ?= "auto"

# Device data lives in /usr/share/sw5100-lxc-android/ (formats: see
# sw5100-lxc-android-start.sh). A device adds its mask-rc.list,
# disable-services.list, delete-lines.list, props.list, overlay/ and
# pre-start-hooks/ (installed as pre-start.d/) to SRC_URI from a bbappend;
# they are installed after the defaults here.
#
# defaults/overlay holds the rc files of all three servicemanagers
# (servicemanager, hwservicemanager, vndservicemanager). Each runs the stock
# Android binary with libselinux_stubs.so LD_PRELOADed -- this is exactly what
# UBPorts does (their `mount` shows all three .rc files bind-mounted from
# system_b, each adding `setenv LD_PRELOAD /system/lib/libselinux_stubs.so`).
# The stub no-ops libselinux so the binaries neither abort on the missing
# selinuxfs (apparmor kernel = no selinuxfs) NOR fail-closed on their
# addService SELinux access-check. Without it:
#   - vndservicemanager aborts (selinux_status_open) -> its onrestart
#     class_restart hal cascades and crash-loops the display HALs;
#   - the servicemanagers' access-checks fail-closed, so vendor services can't
#     register: the Qualcomm composer never acquires `display.qservice` on
#     vndbinder (HWCSession::Init -> "Cannot initialize composer") and never
#     registers IComposer on hwbinder -> lipstick hangs in
#     getService(composer@2.1) / "failed to get hwcomposer service", no pixels.
# libselinux_stubs.so ships at /system/lib/ in the Halium-13 rootfs.img.
# servicemanager.rc also disables media.swcodec (software codecs; it polls the
# masked vendor codec HAL once a second forever) and statsd (framework
# metrics), which come from APEX rc files that cannot be masked at the source.
LXC_ANDROID_LISTS = "mask-rc.list disable-services.list delete-lines.list props.list"

# The vendor metrics clients wait for IStats once a second when no provider is
# there; sw5100-istats-sink accepts and drops their atoms.
RDEPENDS:${PN} = "lxc util-linux-nsenter sw5100-istats-sink"

RREPLACES:${PN} = "aurora-lxc-android"
RCONFLICTS:${PN} = "aurora-lxc-android"

do_install() {
    install -d ${D}${localstatedir}/lib/lxc/android \
               ${D}${localstatedir}/lib/lxc/android/pre-start.d \
               ${D}${localstatedir}/lib/lxc/android/overrides \
               ${D}${localstatedir}/lib/lxc/android/rootfs

    install -m 0644 ${UNPACKDIR}/android-rootfs.img ${D}${localstatedir}/lib/lxc/android/
    install -m 0644 ${UNPACKDIR}/config             ${D}${localstatedir}/lib/lxc/android/
    install -m 0755 ${UNPACKDIR}/mount.sh           ${D}${localstatedir}/lib/lxc/android/
    install -m 0755 ${UNPACKDIR}/pre-start.sh       ${D}${localstatedir}/lib/lxc/android/
    install -m 0755 ${UNPACKDIR}/post-stop.sh       ${D}${localstatedir}/lib/lxc/android/
    install -m 0755 ${UNPACKDIR}/mount-binder.sh    ${D}${localstatedir}/lib/lxc/android/

    # UBPorts' config sets `lxc.apparmor.profile = unconfined` but
    # meta-virtualization's liblxc is built without AppArmor, we don't want it.
    sed -i '/^lxc\.apparmor\./d' ${D}${localstatedir}/lib/lxc/android/config

    # Share the host's IPC namespace with the container.
    #
    # Daemons on the host (sensorfwd's HybrisManager, ngfd-droid-vibrator,
    # bluebinder, etc.) reach Android HALs by talking to hwservicemanager over
    # /dev/hwbinder. The binder driver isolates state per IPC namespace -- with
    # the default LXC setup, the container creates a separate IPC ns, so host's
    # /dev/hwbinder is an empty binder context.
    sed -i 's/^lxc\.namespace\.keep[[:space:]]*=.*$/lxc.namespace.keep = net user ipc/' \
        ${D}${localstatedir}/lib/lxc/android/config

    # Drop CAP_SYS_BOOT inside the container. Android's init responds to a
    # crash-looping critical service (servicemanager, etc.) by calling reboot()
    # -- with CAP_SYS_BOOT retained, that reboots the host.
    echo 'lxc.cap.drop = sys_boot' >> ${D}${localstatedir}/lib/lxc/android/config

    # Drop CAP_SYS_TIME inside the container. CLOCK_REALTIME is NOT namespaced,
    # so the container shares the host's wall clock. At boot Android's userspace
    # (system_server / AlarmManager / a time HAL) sets the system clock from the
    # pm8xxx RTC, which on aurora is VOLATILE and reads ~1970 -- stomping the
    # correct time that swclock-offset restored at boot (and that DSME, with the
    # read-only-RTC kernel patch, deliberately refuses to source from the RTC).
    # This was the "date resets to 1970 on every reboot" bug: not DSME, timed,
    # timedated nor the kernel, but the container settimeofday()'ing the shared
    # clock to the raw RTC right after it starts. Without CAP_SYS_TIME the
    # container's settimeofday/clock_settime return EPERM, so it can no longer
    # move the host clock; Android tolerates the failure and the host time set by
    # swclock-offset / the phone (timedated) survives.
    echo 'lxc.cap.drop = sys_time' >> ${D}${localstatedir}/lib/lxc/android/config

    # init.qcom.rc and init.qti.kernel.rc write "6 6 1 7" / "4 6 1 7" to
    # /proc/sys/kernel/printk: that is the host kernel's console loglevel and
    # the writes undo the 8 aurora-warm-reset sets so the ramoops console keeps
    # its info lines. Give the container a /dev/null in that file's place.
    echo 'lxc.mount.entry = /dev/null proc/sys/kernel/printk none bind,create=file 0 0' \
        >> ${D}${localstatedir}/lib/lxc/android/config

    # Capture container stdout/stderr so debugging is possible. Android init
    # redirects its own stdio to /dev/null and logs via /dev/kmsg, but the
    # bionic linker writes early warnings to stderr before that redirect runs.
    echo 'lxc.console.logfile = /var/log/lxc-android-console.log' >> ${D}${localstatedir}/lib/lxc/android/config
    echo 'lxc.console.buffer.size = 1MB' >> ${D}${localstatedir}/lib/lxc/android/config

    # Second mount hook: create /dev/{binder,hwbinder,vndbinder} inside the
    # container. Without these, servicemanager dies "cannot open /dev/binder"
    # and Android init crash-loops it. lxc.hook.mount is cumulative; this runs
    # after the tarball's mount.sh.
    echo 'lxc.hook.mount = /var/lib/lxc/android/mount-binder.sh' >> ${D}${localstatedir}/lib/lxc/android/config

    # Off-mode-charging boots carry androidboot.mode=charger in the bootconfig
    # and Android init would skip late-init (no HALs). The start script writes
    # a copy with the mode forced to normal; show that one to the container.
    echo 'lxc.mount.entry = /run/lxc-android-bootconfig proc/bootconfig none bind,ro,optional 0 0' \
        >> ${D}${localstatedir}/lib/lxc/android/config

    # Optional pre-start.d/ and overrides/ from the bundle.
    if [ -n "$(ls -A ${UNPACKDIR}/pre-start.d 2>/dev/null)" ]; then
        cp -a --no-preserve=ownership ${UNPACKDIR}/pre-start.d/. ${D}${localstatedir}/lib/lxc/android/pre-start.d/
        chmod 0755 ${D}${localstatedir}/lib/lxc/android/pre-start.d/*
    fi
    if [ -n "$(ls -A ${UNPACKDIR}/overrides 2>/dev/null)" ]; then
        cp -a --no-preserve=ownership ${UNPACKDIR}/overrides/. ${D}${localstatedir}/lib/lxc/android/overrides/
    fi

    # systemd unit + start script
    install -d ${D}${libexecdir}
    install -m 0755 ${UNPACKDIR}/sw5100-lxc-android-start.sh \
        ${D}${libexecdir}/sw5100-lxc-android-start

    # HAL-readiness barrier: waits (via lshal) until the HALs in
    # SW5100_ANDROID_READY_HALS are actually registered, then drops /run/android-hal-ready
    # so HAL clients don't race HAL registration. See android-hal-ready-check.sh.
    install -m 0755 ${UNPACKDIR}/android-hal-ready-check.sh \
        ${D}${libexecdir}/android-hal-ready-check
    install -m 0755 ${UNPACKDIR}/android-hal-ready-wait \
        ${D}${libexecdir}/android-hal-ready-wait

    install -d ${D}${systemd_unitdir}/system
    install -m 0644 ${UNPACKDIR}/lxc-android.service \
        ${D}${systemd_unitdir}/system/lxc-android.service
    install -m 0644 ${UNPACKDIR}/lxc-android-rootfs.mount \
        ${D}${systemd_unitdir}/system/var-lib-lxc-android-rootfs.mount
    install -m 0644 ${UNPACKDIR}/android-hal-ready.service \
        ${D}${systemd_unitdir}/system/android-hal-ready.service

    # bluebinder ordering drop-in: see the comment in bluebinder-sw5100.conf.
    install -d ${D}${systemd_unitdir}/system/bluebinder.service.d
    install -m 0644 ${UNPACKDIR}/bluebinder-sw5100.conf \
        ${D}${systemd_unitdir}/system/bluebinder.service.d/50-sw5100.conf

    install -d ${D}${sysconfdir}/default
    printf '%s="%s"\n' \
        SW5100_ANDROID_BIND_PARTITIONS "${SW5100_ANDROID_BIND_PARTITIONS}" \
        SW5100_ANDROID_DATA_SIZE "${SW5100_ANDROID_DATA_SIZE}" \
        SW5100_ANDROID_READY_HALS "${SW5100_ANDROID_READY_HALS}" \
        SW5100_ANDROID_READY_TIMEOUT "${SW5100_ANDROID_READY_TIMEOUT}" \
        SW5100_ANDROID_RESTART_UNREGISTERED "${SW5100_ANDROID_RESTART_UNREGISTERED}" \
        SW5100_ANDROID_FLATTENED_APEX "${SW5100_ANDROID_FLATTENED_APEX}" \
        SW5100_ANDROID_SELINUX_POLICY "${SW5100_ANDROID_SELINUX_POLICY}" \
        > ${D}${sysconfdir}/default/sw5100
    chmod 0644 ${D}${sysconfdir}/default/sw5100

    install -d ${D}${datadir}/sw5100-lxc-android/overlay
    for l in ${LXC_ANDROID_LISTS}; do
        : > ${D}${datadir}/sw5100-lxc-android/$l
        for f in ${UNPACKDIR}/defaults/$l ${UNPACKDIR}/$l; do
            if [ -f $f ]; then
                cat $f >> ${D}${datadir}/sw5100-lxc-android/$l
            fi
        done
        chmod 0644 ${D}${datadir}/sw5100-lxc-android/$l
    done
    for d in ${UNPACKDIR}/defaults/overlay ${UNPACKDIR}/overlay; do
        if [ -d $d ]; then
            cp -R --no-preserve=ownership $d/. ${D}${datadir}/sw5100-lxc-android/overlay/
        fi
    done
    find ${D}${datadir}/sw5100-lxc-android/overlay -type f -exec chmod 0644 {} +
    if [ -d ${UNPACKDIR}/pre-start-hooks ]; then
        install -d ${D}${datadir}/sw5100-lxc-android/pre-start.d
        install -m 0755 ${UNPACKDIR}/pre-start-hooks/*.sh ${D}${datadir}/sw5100-lxc-android/pre-start.d/
    fi

    # journald drop-in: keep journald from ingesting kmsg. Vendor kernel
    # drivers (eg: sw5100_bms) storm kmsg when no Android daemon is feeding
    # them, which floods journald and stalls systemd.
    install -d ${D}${sysconfdir}/systemd/journald.conf.d
    install -m 0644 ${UNPACKDIR}/no-kmsg.conf \
        ${D}${sysconfdir}/systemd/journald.conf.d/50-no-kmsg.conf
}

# Skip QA on shipped Android files.
do_package_qa() {
}

SYSTEMD_SERVICE:${PN} = "lxc-android.service var-lib-lxc-android-rootfs.mount android-hal-ready.service"
SYSTEMD_AUTO_ENABLE:${PN} = "enable"
FILES:${PN} = "${localstatedir}/lib/lxc/android \
               ${libexecdir}/sw5100-lxc-android-start \
               ${libexecdir}/android-hal-ready-check \
               ${libexecdir}/android-hal-ready-wait \
               ${systemd_unitdir}/system/lxc-android.service \
               ${systemd_unitdir}/system/var-lib-lxc-android-rootfs.mount \
               ${systemd_unitdir}/system/android-hal-ready.service \
               ${systemd_unitdir}/system/bluebinder.service.d/50-sw5100.conf \
               ${sysconfdir}/systemd/journald.conf.d/50-no-kmsg.conf \
               ${sysconfdir}/default/sw5100 \
               ${datadir}/sw5100-lxc-android"
EXCLUDE_FROM_SHLIBS = "1"
