SUMMARY = "External audio modules for triggerfish"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://NOTICE;md5=53c09804050a00b1d27bd609c4e1fc5a"
COMPATIBLE_MACHINE = "triggerfish"

inherit module kernel-module-split

SRC_URI = " git://android.googlesource.com/kernel/msm-extra;branch=android-msm-sole-4.9-pie-wear-mr1;protocol=https \
        file://0001-Make-warnings-non-fatal.patch \
        file://0002-Avoid-shell-expansion-in-recursively-expanded-variab.patch \
        file://0003-Remove-export-from-Kbuild-files.patch \
        file://0004-Build-out-of-tree-for-the-msm8909-BG-codec.patch \
"
SRCREV = "bc58fe9c0f16b47091900ed6966ccc4239f03661"
LINUX_VERSION ?= "4.9"
PV = "${LINUX_VERSION}+pie"
B = "${S}"

DEPENDS = "virtual/kernel virtual/cross-cc"

EXTRA_OEMAKE = " KERNEL_SRC="${STAGING_KERNEL_DIR}" M="${S}""

RPROVIDES:${PN} += "kernel-module-audio-adsp-loader"
RPROVIDES:${PN} += "kernel-module-audio-apr"
RPROVIDES:${PN} += "kernel-module-audio-bg-codec"
RPROVIDES:${PN} += "kernel-module-audio-bg-glink"
RPROVIDES:${PN} += "kernel-module-audio-machine"
RPROVIDES:${PN} += "kernel-module-audio-mbhc"
RPROVIDES:${PN} += "kernel-module-audio-native"
RPROVIDES:${PN} += "kernel-module-audio-pinctrl-wcd"
RPROVIDES:${PN} += "kernel-module-audio-platform"
RPROVIDES:${PN} += "kernel-module-audio-q6"
RPROVIDES:${PN} += "kernel-module-audio-q6-notifier"
RPROVIDES:${PN} += "kernel-module-audio-stub"
RPROVIDES:${PN} += "kernel-module-audio-swr"
RPROVIDES:${PN} += "kernel-module-audio-swr-ctrl"
RPROVIDES:${PN} += "kernel-module-audio-usf"
RPROVIDES:${PN} += "kernel-module-audio-wcd9335"
RPROVIDES:${PN} += "kernel-module-audio-wcd9xxx"
RPROVIDES:${PN} += "kernel-module-audio-wcd-core"
RPROVIDES:${PN} += "kernel-module-audio-wcd-cpe"
RPROVIDES:${PN} += "kernel-module-audio-wglink"
