SUMMARY = "Aurora flashable boot artifacts: boot.img, vendor_kernel_boot.img, init_boot.img"
DESCRIPTION = "\
Builds the three .img files aurora's bootloader expects, end-to-end from \
bitbake-built inputs: \
\
 - boot.img            = our linux-aurora kernel Image, empty ramdisk, \
                         mkbootimg header v4 \
 - vendor_kernel_boot  = ramdisk (kernel modules per aurora-vkb-modules.lst, \
                         KMI-CRC-gated against this kernel) + DTB with \
                         ramoops node injected, mkbootimg header v4 \
 - init_boot.img       = initramfs-android-image's cpio.gz, repacked as \
                         lz4, mkbootimg header v4 \
\
The base DTB is shipped as a static input (vkb-base.dtb) -- the kernel \
doesn't build dtbs from gki_defconfig, and aurora's runtime DT is the \
bootloader-assembled one anyway."

require recipes-bsp/sw5100-boot-images/sw5100-boot-images.inc

SRC_URI += "\
    file://aurora-vkb-modules.lst \
    file://static/modules.alias \
    file://static/modules.softdep \
    file://static/modules.load.charger \
    file://static/modules.dep \
    file://static/vkb-base.dtb \
"

COMPATIBLE_MACHINE = "aurora"

SW5100_VKB_MODULES = "aurora-vkb-modules.lst"
SW5100_VKB_BASE_DTBS = "static/vkb-base.dtb"
SW5100_SPLASH_WIDTH = "384"
SW5100_SPLASH_HEIGHT = "384"

# ─── Kernel artifact paths ───
# linux-aurora builds out-of-tree: source in STAGING_KERNEL_DIR,
# .config/Image/Module.symvers in STAGING_KERNEL_BUILDDIR. .ko's install into
# the recipe's package/ via kernel.bbclass.
# layer.conf appends ${LAYERDIR} to BBPATH, so this layer-root-relative
# require resolves from any recipe in meta-aurora.
require recipes-kernel/linux/linux-aurora-version.inc
KMODVER ?= "${AURORA_KERNEL_VERSION}"
# linux-aurora's workdir uses ${MACHINE}${TARGET_VENDOR}-${TARGET_OS}
# (= aurora-oe-linux-gnueabi). do_install drops .ko's into package/.
LINUX_AURORA_WORKDIR ?= "${TMPDIR}/work/${MACHINE}${TARGET_VENDOR}-${TARGET_OS}/linux-aurora/${KMODVER}+git"
SW5100_KERNEL_PKGDIR ?= "${LINUX_AURORA_WORKDIR}/package/usr/lib/modules/${KMODVER}/kernel"
# linux-aurora keeps its build artifacts in its own workdir's build/
# (out-of-tree B != S). STAGING_KERNEL_BUILDDIR is empty because we don't go
# through the standard kernel.bbclass staging for these.
SW5100_KERNEL_IMAGE ?= "${LINUX_AURORA_WORKDIR}/build/arch/arm64/boot/Image"
SW5100_KERNEL_SYMVERS ?= "${LINUX_AURORA_WORKDIR}/build/Module.symvers"
