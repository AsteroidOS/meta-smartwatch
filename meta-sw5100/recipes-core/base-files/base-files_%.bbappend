FILESEXTRAPATHS:prepend:sw5100 := "${THISDIR}/${PN}:"
COMPATIBLE_MACHINE:sw5100 = "sw5100"

# The Android partitions sw5100-dm-super maps: SW5100_ANDROID_PARTITIONS are
# mounted read-only under /android, system_dlkm and metadata in the container
# root, and the modem partition, when SW5100_SLOT_PARTITIONS lists it, at
# /android/vendor/firmware_mnt. Every line is nofail with a 20 s device
# timeout, so a missing device costs the units that need it, never the boot;
# those units order themselves with RequiresMountsFor=.
do_install:append:sw5100() {
    if [ -n "${SW5100_ANDROID_PARTITIONS}" ]; then
        dm=/dev/disk/by-id/dm-uuid-android
        req=x-systemd.device-timeout=20s,x-systemd.requires=sw5100-dm-super.service
        {
            echo "# Android partitions, mapped by sw5100-dm-super"
            for p in ${SW5100_ANDROID_PARTITIONS}; do
                echo "$dm-$p /android/$p ext4 ro,nosuid,nodev,nofail,$req 0 0"
            done
            echo "$dm-system_dlkm /var/lib/lxc/android/rootfs/system_dlkm ext4 ro,nofail,$req 0 0"
            echo "PARTLABEL=metadata /var/lib/lxc/android/rootfs/metadata ext4 noatime,nosuid,nodev,discard,nofail 0 0"
            case " ${SW5100_SLOT_PARTITIONS} " in
                *" modem "*)
                    echo "$dm-modem /android/vendor/firmware_mnt vfat ro,uid=1000,gid=1000,fmask=0337,dmask=0227,nofail,$req 0 0" ;;
            esac
        } >> ${D}${sysconfdir}/fstab
    fi
}
