# Common machine settings for Qualcomm MSM8226 / APQ8026 smartwatches running
# the shared mainline-based kernel (linux-msm8226-mainline). A device layer's
# <device>-mainline.conf requires this and sets:
#   KERNEL_DEVICETREE            dtb path relative to arch/arm/boot/dts
#   MKBOOTIMG_BOARD              board name stamped into boot.img
#   INITRAMFS_SDCARD_PARTITION   userdata partition holding the rootfs
#   KMS_OUTPUT_MODE              panel resolution for the compositor

require conf/machine/include/arm/armv7a/tune-cortexa7.inc
DEFAULTTUNE = "armv7vehf-neon"

MACHINEOVERRIDES =. "msm8226-mainline:"

MACHINE_FEATURES = "alsa bluetooth usbgadget usbhost ext2"

# Mainline kernel: only the configfs gadget framework, no /sys/class/android_usb.
USB_MODED_STACK = "configfs"

# msm_serial on mainline is ttyMSM0 (ttyHSL0 on the Android trees)
# ttyMSM0 is the UART (not wired out on the watches); ttyGS0 is the USB CDC ACM
# console that usb-moded's developer_mode adds (see the usb-moded bbappend).
SERIAL_CONSOLES = "115200;ttyMSM0 115200;ttyGS0"

IMAGE_FSTYPES += "ext4"
IMAGE_ROOTFS_ALIGNMENT = "4"

# Render with mesa/freedreno on the Adreno 305 instead of libhybris
PREFERRED_PROVIDER_virtual/mesa ?= "mesa"
PREFERRED_PROVIDER_virtual/egl ?= "mesa"
PREFERRED_PROVIDER_virtual/libgl ?= "mesa"
PREFERRED_PROVIDER_virtual/libgbm ?= "mesa"
PREFERRED_PROVIDER_virtual/gles ?= "mesa"
PREFERRED_PROVIDER_virtual/libgles1 ?= "mesa"
PREFERRED_PROVIDER_virtual/libgles2 ?= "mesa"

PREFERRED_PROVIDER_virtual/kernel = "linux-msm8226-mainline"
KERNEL_IMAGETYPE = "zImage"

# The known msm8226 watches share these boot.img offsets; override per machine if the stock boot.img differs
MKBOOTIMG_ARGS ?= "--base 0x00000000 --kernel_offset 0x00008000 --ramdisk_offset 0x02000000 --tags_offset 0x01e00000 --pagesize 2048"
# Shared command line.
# msm.allow_vram_carveout=1: msm8226 has no IOMMU node in the mainline DT;
# without this the a3xx driver refuses to start ("No memory protection without
# IOMMU") and takes the whole DRM device (and the display) down with it. The
# GPU then uses the VRAM carveout, like the downstream kernels did.
# console=ttyGS0: kernel messages on the USB ACM port (bring-up aid, see defconfig)
# reboot=warm: the PMIC PS_HOLD reset keeps DDR and IMEM, so `reboot bootloader`
# reaches lk2nd/LK fastboot (IMEM reboot-mode cookie) and the ramoops console
# log of a crashed kernel survives into the next boot (see the README).
# panic=10: a panicking kernel reboots instead of sitting dark (the only
# console is the USB gadget, which does not exist before userspace).
MSM8226_CMDLINE_BASE = "msm.allow_vram_carveout=1 console=ttyGS0,115200 reboot=warm panic=10"
MKBOOTIMG_CMDLINE ?= "${MSM8226_CMDLINE_BASE}"

# Consumed by the bbappends in meta-msm8226
INITRAMFS_SDCARD_PARTITION ?= ""
KMS_OUTPUT_NAME ?= "DSI-1"
KMS_OUTPUT_MODE ?= "320x320"

MACHINE_ESSENTIAL_EXTRA_RDEPENDS += "kernel-modules mesa linux-firmware-qcom-adreno-a3xx wireless-regdb-static"
