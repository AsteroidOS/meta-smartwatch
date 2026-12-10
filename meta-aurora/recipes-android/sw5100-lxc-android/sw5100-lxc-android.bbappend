# aurora's data for the shared container (formats: see
# sw5100-lxc-android-start.sh in meta-sw5100).
#
# overlay/vendor/etc/init.insmod.{sw5100,aurora}.cfg are setprop-only
# versions of the vendor's module lists. Android init blocks the display HAL
# on `wait_for_prop vendor.*.modules.ready`, which init.insmod.sh sets only
# after its modprobe pass. But every module in /vendor/lib/modules is a
# stock-WearOS-kernel module and fails to insmod on aurora's from-source
# kernel with "Exec format error" (vermagic mismatch) -- the common cfg tries
# all ~271, the device cfg 4 more -- while the host has already loaded the
# correct from-source modules. Those ~275 failing modprobes cost ~7s of boot
# before the composer can start; with these cfgs the ready props fire at once.
#
# overlay/system/etc/vintf/manifest/android.frameworks.stats@1.0-service.xml
# declares the AIDL android.frameworks.stats.IStats/default next to the HIDL
# one. mcu_mgmtd treats it as mandatory: if AServiceManager_isDeclared()
# returns false, its stats thread gives up after twenty retries and exits the
# whole process, and Android init's restart reloads the MCU firmware under
# long-lived sensor clients every three minutes.
FILESEXTRAPATHS:prepend:aurora := "${THISDIR}/${PN}:"
SRC_URI:append:aurora = " \
    file://mask-rc.list \
    file://disable-services.list \
    file://delete-lines.list \
    file://props.list \
    file://overlay \
"

# The rootfs mount and the container order themselves after
# aurora-vendor-mount.service, which maps and mounts /android/vendor.
RDEPENDS:${PN}:append:aurora = " aurora-vendor-mount"
