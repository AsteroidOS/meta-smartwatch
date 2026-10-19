# eglfs_kms on the msm DRM device; the panel exposes a single fixed mode on
# ${KMS_OUTPUT_NAME}, taken from the machine config.
# The launcher already loads the evdevtouch plugin (-plugin evdevtouch); eglfs
# must not add its own libinput handler or every finger shows up twice and the
# border gestures never complete.
do_install:append:msm8226-mainline() {
    printf '%s\n' \
        'QT_QPA_EGLFS_ALWAYS_SET_MODE=1' \
        'QT_QPA_EGLFS_KMS_ATOMIC=1' \
        'QT_QPA_EGLFS_KMS_CONFIG=/var/lib/environment/compositor/kms.json' \
        'QT_QPA_EGLFS_DISABLE_INPUT=1' \
        > ${D}/var/lib/environment/compositor/20-device.conf
    printf '%s\n' \
        '{' \
        '  "device": "/dev/dri/card0",' \
        '  "hwcursor": false,' \
        '  "outputs": [' \
        '    { "name": "${KMS_OUTPUT_NAME}", "mode": "${KMS_OUTPUT_MODE}" }' \
        '  ]' \
        '}' \
        > ${D}/var/lib/environment/compositor/kms.json
}
