#!/bin/sh
# Derive PulseAudio's droid audio policy configuration from the vendor image's.
# The vendor file includes /vendor/etc/usb_audio_policy_configuration.xml,
# which the vendor image does not ship, and libdroid-util rejects the whole
# file over the missing include. The copy leaves that include out.
set -eu

SRC=/vendor/etc/audio_policy_configuration.xml
DST=${1:-/etc/pulse/triggerfish-audio-policy.xml}

sed '/usb_audio_policy_configuration\.xml/d' "$SRC" > "$DST.new"

if ! grep -q 'mixPort name="primary output"' "$DST.new"; then
    echo "triggerfish-audio-policy: no primary output in $SRC" >&2
    rm -f "$DST.new"
    exit 1
fi

mv "$DST.new" "$DST"
