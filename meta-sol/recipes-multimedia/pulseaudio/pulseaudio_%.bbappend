# default.pa is stock except for an explicit config= on module-droid-card.
# libdroid-util searches four fixed paths and sol keeps its policy one level
# below them, in /vendor/etc/audio/sku_monaco/. android-audio-policy.service
# (sw5100-lxc-android.bbappend) writes the file named here before the user
# session starts.
FILESEXTRAPATHS:prepend:sol := "${THISDIR}/pulseaudio:"
