SUMMARY = "sol flashable boot artifacts: boot.img, vendor_kernel_boot.img, init_boot.img"
DESCRIPTION = "\
Builds the three .img files sol's bootloader expects, end-to-end from \
bitbake-built inputs: \
\
 - boot.img            = our linux-sol kernel Image, empty ramdisk, \
                         mkbootimg header v4 \
 - vendor_kernel_boot  = ramdisk (kernel modules per sol-vkb-modules.lst, \
                         KMI-CRC-gated against this kernel, modules.dep from \
                         depmod) + DTB with ramoops and splash nodes \
                         injected, mkbootimg header v4 \
 - init_boot.img       = initramfs-android-image's cpio.gz, repacked as \
                         lz4, mkbootimg header v4 \
\
The base DTB is fetched as a checksummed stock input (sol-vkb-base-1.0.dtb): \
the kernel doesn't build dtbs from gki_defconfig, and sol's runtime DT is the \
bootloader-assembled one anyway."

require recipes-bsp/sw5100-boot-images/sw5100-boot-images.inc

SRC_URI += "\
    file://sol-vkb-modules.lst \
    https://mowerk.net/asteroidos/sol/sol-vkb-base-1.0.dtb;name=vkbbase \
"
SRC_URI[vkbbase.sha256sum] = "f2a4cb9e5fc25487cb0671db38c4b2aaabf8602883545f23414b5e2f163982d0"

COMPATIBLE_MACHINE = "sol"

SW5100_VKB_MODULES = "sol-vkb-modules.lst"
SW5100_VKB_BASE_DTBS = "sol-vkb-base-1.0.dtb"
SW5100_VKB_DEPMOD = "1"
# sol (the Wi-Fi model this port supports) has no modem: with the node enabled,
# the modem remoteproc fails its firmware load and subsystem restart escalates
# to a full SoC reset about ten seconds after the Android container starts.
SW5100_DTB_DISABLE_NODES = "/soc/remoteproc-mss@6080000"
# Bootloader: "DisplayDxe: Resolution 456x456". The panel node (wj014sgm)
# lives in the dtbo; the RM69090 node in the base DTB is unrelated.
SW5100_SPLASH_WIDTH = "456"
SW5100_SPLASH_HEIGHT = "456"

# ─── Kernel artifact paths ───
# linux-sol builds out-of-tree: Image, Module.symvers and System.map in its
# workdir's build/, the kernel .ko's in its package/.
require recipes-kernel/linux/linux-sol-version.inc
KMODVER ?= "${SOL_KERNEL_VERSION}"
LINUX_SOL_WORKDIR ?= "${TMPDIR}/work/${MACHINE}${TARGET_VENDOR}-${TARGET_OS}/linux-sol/${KMODVER}+git"
SW5100_KERNEL_PKGDIR ?= "${LINUX_SOL_WORKDIR}/package/usr/lib/modules/${KMODVER}/kernel"
SW5100_KERNEL_IMAGE ?= "${LINUX_SOL_WORKDIR}/build/arch/arm64/boot/Image"
SW5100_KERNEL_SYMVERS ?= "${LINUX_SOL_WORKDIR}/build/Module.symvers"
SW5100_KERNEL_SYSMAP ?= "${LINUX_SOL_WORKDIR}/build/System.map"
