#!/system/bin/sh
# Stop on missing firmware or failed preparation; never announce readiness.
set -eu
setprop sys.catshark.radio_ready 0
test -r /firmware/image/modem_pr/mcfg/configs/mcfg_sw
test -r /vendor/radio/qcril_database/qcril.db
test -r /vendor/etc/data/mbn_ota.txt
mkdir -p /data/vendor/radio/modem_config /data/vendor/netmgr /dev/socket/qmux_radio /dev/socket/netmgr
chown radio:radio /data/vendor/radio /data/vendor/netmgr /dev/socket/qmux_radio /dev/socket/netmgr
chmod 0770 /data/vendor/radio /data/vendor/netmgr
chmod 2770 /dev/socket/qmux_radio
chmod 0750 /dev/socket/netmgr
cp -R /firmware/image/modem_pr/mcfg/configs/mcfg_sw /data/vendor/radio/modem_config/
cp /vendor/etc/data/mbn_ota.txt /data/vendor/radio/modem_config/
cp /vendor/radio/qcril_database/qcril.db /data/vendor/radio/qcril_prebuilt.db
chown -R radio:radio /data/vendor/radio
chmod -R 0770 /data/vendor/radio/modem_config
chmod 0660 /data/vendor/radio/qcril_prebuilt.db
echo 1 > /data/vendor/radio/copy_complete
chown radio:radio /data/vendor/radio/copy_complete
chmod 0660 /data/vendor/radio/copy_complete
setprop sys.catshark.radio_ready 1
