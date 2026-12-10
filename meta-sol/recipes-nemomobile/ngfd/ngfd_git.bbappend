# sol keeps its own ffmemless configuration (see ngfd/50-ffmemless.ini): every
# event plays the FF_PERIODIC sine fall-back for haptic.duration ms. meta-sw5100
# sets press and notification durations; alarm and ringtone loop with
# sound.repeat = true upstream, so each pulse is pinned to the BUZZGEN
# single-shot ceiling of about 1020 ms (255 * 4 ms).
FILESEXTRAPATHS:prepend:sol := "${THISDIR}/ngfd:"

do_install:append:sol() {
    for e in alarm ringtone; do
        f=${D}/usr/share/ngfd/events.d/${e}.ini
        if [ -f "$f" ]; then
            sed -i '/^haptic\.duration/d' "$f"
            echo 'haptic.duration = 1000' >> "$f"
        fi
    done
}
