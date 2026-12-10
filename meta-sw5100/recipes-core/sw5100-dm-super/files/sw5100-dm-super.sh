#!/bin/sh
# Map the Android logical partitions of one slot inside super with
# dm-linear, from super's own LP metadata (what lpdump prints). Two watches on
# the same factory build can hold the same partitions in a different order, so
# no offsets are fixed here.
#
# Each device keeps its Android name (vendor_a), because Android's vold looks
# the logical partitions up by name and aborts when one is missing. Each also
# gets the dm UUID android-<name without the slot suffix>, so libdevmapper's
# udev rules create /dev/disk/by-id/dm-uuid-android-<name>, which fstab mounts.
#
# Settings in /etc/default/sw5100-dm-super:
#   SW5100_SUPER_SLOT       booted (follow androidboot.slot_suffix), a, b, or
#                           empty for a device without slots
#   SW5100_SLOT_PARTITIONS  GPT partitions mapped whole under a slot-free UUID
#                           (android-<name>), e.g. modem
set -e
. /etc/default/sw5100-dm-super

fail() { echo "sw5100-dm-super: $*" >&2; exit 1; }

# The kernel name (mmcblk0p80) of the GPT partition called $1.
part_dev() {
    for u in /sys/class/block/*/uevent; do
        grep -qx "PARTNAME=$1" "$u" || continue
        sed -n 's/^DEVNAME=//p' "$u"
        return 0
    done
    return 1
}

case "$SW5100_SUPER_SLOT" in
    booted)
        SUFFIX=$(sed -n 's/^androidboot\.slot_suffix = "\(.*\)"$/\1/p' /proc/bootconfig 2>/dev/null || true)
        [ -n "$SUFFIX" ] || \
            SUFFIX=$(tr ' ' '\n' < /proc/cmdline | sed -n 's/^androidboot\.slot_suffix=//p')
        ;;
    a|b) SUFFIX=_$SW5100_SUPER_SLOT ;;
    "") SUFFIX= ;;
    *) fail "SW5100_SUPER_SLOT='$SW5100_SUPER_SLOT': use booted, a, b or nothing" ;;
esac

dm_create() {
    name=$1 uuid=$2 table=$3
    if [ -b "/dev/mapper/$name" ]; then
        echo "sw5100-dm-super: /dev/mapper/$name exists, skipping"
        return 0
    fi
    printf '%s' "$table" | dmsetup create "$name" --uuid "$uuid"
    echo "sw5100-dm-super: created /dev/mapper/$name ($uuid)"
}

dev=$(part_dev super) || fail "no GPT partition named super"
SUPER=/dev/$dev

# LP layout (liblp): 4096 reserved bytes, the geometry and its backup (4096
# each), then one primary metadata copy per slot of metadata_max_size bytes.
LP=/run/sw5100-super-lp.bin
dd if="$SUPER" of="$LP" bs=4096 count=2 2>/dev/null
u32() { od -An -tu4 -j "$1" -N4 "$LP" | tr -d ' \n'; }
u64() { od -An -tu8 -j "$1" -N8 "$LP" | tr -d ' \n'; }
[ "$(u32 4096)" = 1634485351 ] || fail "no LP geometry on $SUPER"
MAX=$(u32 4136)
SLOTS=$(u32 4140)
case "$SUFFIX" in _b) INDEX=1 ;; *) INDEX=0 ;; esac
if [ "$INDEX" -ge "$SLOTS" ]; then
    echo "sw5100-dm-super: super holds $SLOTS metadata slot(s), reading slot 0 for $SUFFIX"
    INDEX=0
fi
M=$((12288 + INDEX * MAX))
dd if="$SUPER" of="$LP" bs=4096 count=$(((M + MAX) / 4096)) 2>/dev/null
[ "$(u32 $M)" = 1095520304 ] || fail "no LP metadata header for slot index $INDEX on $SUPER"
T=$((M + $(u32 $((M + 8)))))
P_OFF=$(u32 $((M + 80))); P_NUM=$(u32 $((M + 84))); P_SZ=$(u32 $((M + 88)))
E_OFF=$(u32 $((M + 92))); E_SZ=$(u32 $((M + 100)))

# Every partition of the slot is mapped, not only the mounted ones: vold
# enumerates them all.
found=0
listed=""
i=0
while [ $i -lt "$P_NUM" ]; do
    p=$((T + P_OFF + i * P_SZ))
    i=$((i + 1))
    name=$(dd if="$LP" bs=1 skip=$p count=36 2>/dev/null | tr -d '\000')
    listed="$listed $name"
    case $name in *"$SUFFIX") ;; *) continue ;; esac
    first=$(u32 $((p + 40))); n=$(u32 $((p + 44)))
    [ "$n" -gt 0 ] || continue
    table=""; start=0; j=0
    while [ $j -lt "$n" ]; do
        e=$((T + E_OFF + (first + j) * E_SZ))
        len=$(u64 $e); off=$(u64 $((e + 12)))
        [ "$(u32 $((e + 8)))" = 0 ] && [ "$(u32 $((e + 20)))" = 0 ] || \
            fail "$name: extent $j is not a linear range of $SUPER"
        table="$table$start $len linear $SUPER $off
"
        start=$((start + len)); j=$((j + 1))
    done
    dm_create "$name" "android-${name%"$SUFFIX"}" "$table"
    found=$((found + 1))
done
rm -f "$LP"
[ "$found" -gt 0 ] || fail "no partition with extents for slot '$SUFFIX' in super (found:$listed)"

for part in $SW5100_SLOT_PARTITIONS; do
    dev=$(part_dev "$part$SUFFIX") || dev=$(part_dev "$part") || \
        fail "no GPT partition named $part$SUFFIX or $part"
    size=$(cat /sys/class/block/$dev/size)
    dm_create "$part$SUFFIX" "android-$part" "0 $size linear /dev/$dev 0
"
done
