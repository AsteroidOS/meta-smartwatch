# Boot image recipe body for SW5100 (monaco) watches: boot.img,
# vendor_kernel_boot.img and init_boot.img. The device recipe requires this
# file and sets COMPATIBLE_MACHINE, its module manifest and base DTB
# (SW5100_VKB_MODULES, SW5100_VKB_BASE_DTBS, both in its SRC_URI), the panel
# size (SW5100_SPLASH_WIDTH, SW5100_SPLASH_HEIGHT) and the kernel artifact
# paths (SW5100_KERNEL_PKGDIR, SW5100_KERNEL_IMAGE, SW5100_KERNEL_SYMVERS,
# KMODVER).
#
# modules.dep, modules.alias and modules.softdep come from the device's
# static/ files, or with SW5100_VKB_DEPMOD = "1" from depmod over the shipped
# modules (needs SW5100_KERNEL_SYSMAP; SW5100_VKB_STRICT_SYMBOLS = "1" fails
# the build on an unresolved symbol).

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI = "file://sw5100-vkb-assemble.py"
S = "${UNPACKDIR}"

SW5100_VKB_MODULES ??= ""
SW5100_VKB_BASE_DTBS ??= ""
SW5100_SPLASH_WIDTH ??= ""
SW5100_SPLASH_HEIGHT ??= ""
SW5100_VKB_DEPMOD ?= "0"
SW5100_VKB_STRICT_SYMBOLS ?= "1"
# Device tree nodes (full paths) to disable in the base DTB, for hardware a
# device does not have.
SW5100_DTB_DISABLE_NODES ??= ""

# DEPENDS:
#  - virtual/kernel: provides Image + Module.symvers + kernel-built .ko's
#                    (we read them out of the kernel's workdir).
#  - linux-${MACHINE}-modules: techpack .ko's, staged into our sysroot.
#  - initramfs-android-image: init_boot.img ramdisk content (cpio.gz).
#  - mkbootimg-tools-native: provides ${STAGING_BINDIR_NATIVE}/mkbootimg
#  - dtc-native: provides ${STAGING_BINDIR_NATIVE}/fdtput
#  - lz4-native: provides lz4, used to compress the vendor_kernel_boot ramdisk
DEPENDS = "\
    virtual/kernel \
    linux-${MACHINE}-modules \
    initramfs-android-image \
    mkbootimg-tools-native \
    dtc-native \
    lz4-native \
    clang-native \
    ${@oe.utils.conditional('SW5100_VKB_DEPMOD', '1', 'kmod-native', '', d)} \
"
do_compile[depends] += "\
    virtual/kernel:do_compile \
    virtual/kernel:do_install \
    virtual/kernel:do_package \
    initramfs-android-image:do_image_complete \
"

PACKAGES = ""
inherit deploy nopackages

# ─── mkbootimg v4 geometry ───
MKBOOTIMG_BASE          ?= "0x10000000"
MKBOOTIMG_KERNEL_OFFSET ?= "0x00008000"
MKBOOTIMG_RAMDISK_OFFSET ?= "0x01000000"
MKBOOTIMG_TAGS_OFFSET   ?= "0x00000100"
MKBOOTIMG_DTB_OFFSET    ?= "0x01f00000"
MKBOOTIMG_PAGESIZE      ?= "4096"

# ─── Hard ceilings -- match flash-slotB sanity check + deviceinfo. ───
BOOT_IMG_CAP                   ?= "67108864"
VENDOR_KERNEL_BOOT_IMG_CAP     ?= "67108864"
INIT_BOOT_IMG_CAP              ?= "8388608"

# ─── Ramoops region (matches stock dtbo) ───
RAMOOPS_BASE      ?= "0x61f00000"
RAMOOPS_SIZE      ?= "0x400000"
RAMOOPS_RECORD    ?= "0x40000"
RAMOOPS_CONSOLE   ?= "0x200000"
RAMOOPS_PMSG      ?= "0x100000"

# ─── Continuous-splash region (panel size from the device) ───
SW5100_SPLASH_BASE ?= "0x5c000000"
SW5100_SPLASH_FORMAT ?= "x8r8g8b8"

do_compile() {
    set -e

    # ─── Step 2: assemble ramdisk dir via the python helper ───
    if [ -z "${SW5100_VKB_MODULES}" ] || [ -z "${SW5100_VKB_BASE_DTBS}" ]; then
        bbfatal "SW5100_VKB_MODULES and SW5100_VKB_BASE_DTBS must be set"
    fi
    if [ -z "${SW5100_SPLASH_WIDTH}" ] || [ -z "${SW5100_SPLASH_HEIGHT}" ]; then
        bbfatal "SW5100_SPLASH_WIDTH and SW5100_SPLASH_HEIGHT must be set"
    fi
    if [ ! -d "${SW5100_KERNEL_PKGDIR}" ]; then
        bbfatal "kernel modules not at ${SW5100_KERNEL_PKGDIR} -- check virtual/kernel build"
    fi
    if [ ! -f "${SW5100_KERNEL_SYMVERS}" ]; then
        bbfatal "Module.symvers not at ${SW5100_KERNEL_SYMVERS}"
    fi
    rm -rf ${WORKDIR}/vkb_ramdisk
    if [ "${SW5100_VKB_DEPMOD}" = "1" ]; then
        if [ ! -f "${SW5100_KERNEL_SYSMAP}" ]; then
            bbfatal "System.map not at ${SW5100_KERNEL_SYSMAP}"
        fi
        MODINFO="--depmod ${STAGING_DIR_NATIVE}${base_sbindir_native}/depmod --system-map ${SW5100_KERNEL_SYSMAP} --kernel-release ${KMODVER}"
        if [ "${SW5100_VKB_STRICT_SYMBOLS}" = "1" ]; then
            MODINFO="$MODINFO --strict-symbols"
        fi
    else
        MODINFO="--static-dir ${S}/static"
    fi
    python3 ${S}/sw5100-vkb-assemble.py \
        --manifest      ${S}/${SW5100_VKB_MODULES} \
        --kernel-pkgdir "${SW5100_KERNEL_PKGDIR}" \
        --techpack-dir  ${RECIPE_SYSROOT}${nonarch_base_libdir}/modules/${KMODVER}/vendor \
        --symvers       "${SW5100_KERNEL_SYMVERS}" \
        $MODINFO \
        --out           ${WORKDIR}/vkb_ramdisk

    # ─── Step 2.5: strip debug info from aarch64 kernel modules ───
    # This recipe runs in an armv7 context but the vendor kernel modules
    # are aarch64 ELF. The default strip tool silently does nothing on a
    # foreign ELF target, leaving full debug info in every .ko file.
    # llvm-strip from clang-native is architecture-agnostic and correctly
    # strips aarch64 ELF from any build context.
    LLVM_STRIP=$(find ${STAGING_BINDIR_NATIVE} -name "llvm-strip" | head -1)
    if [ -z "$LLVM_STRIP" ]; then
        bbfatal "llvm-strip not found in ${STAGING_BINDIR_NATIVE} -- check clang-native is in DEPENDS"
    fi
    find ${WORKDIR}/vkb_ramdisk -name "*.ko" -exec "$LLVM_STRIP" --strip-debug {} \;
    bbnote "stripped debug info from aarch64 kernel modules"

    # ─── Step 3: ramoops DTB. Base = the device's stock base DTB
    #            (bootloader-approved with qcom,msm-id + qcom,board-id
    #            intact). Inject ramoops node so kernel pstore mounts. ───
    FDTPUT=${STAGING_BINDIR_NATIVE}/fdtput
    # ─── Step 3b: continuous-splash framebuffer node. The bootloader paints
    #     the boot logo into splash_region@${SW5100_SPLASH_BASE} and SDE keeps
    #     scanning it until the composer takes over. qcom-cont-splash-fb binds
    #     this node and exposes that live buffer as /dev/fb0 for psplash.
    #     Geometry is the panel native res, 32bpp xRGB, stride = width*4;
    #     the region is one frame rounded up to 4 KiB. ───
    STRIDE=$(expr ${SW5100_SPLASH_WIDTH} \* 4)
    FRAME=$(printf '0x%x' $(expr \( $STRIDE \* ${SW5100_SPLASH_HEIGHT} + 4095 \) / 4096 \* 4096))
    # Each base DTB gets both nodes; more than one are concatenated in order.
    : > ${WORKDIR}/dtb-ramoops.dtb
    for dtb in ${SW5100_VKB_BASE_DTBS}; do
        T=${WORKDIR}/dtb-edit.dtb
        cp ${S}/$dtb $T
        N=/reserved-memory/ramoops@61F00000
        "${FDTPUT}" -c $T "$N"
        "${FDTPUT}" -t s $T "$N" compatible ramoops
        "${FDTPUT}"      $T "$N" no-map
        "${FDTPUT}" -t x $T "$N" reg 0 ${RAMOOPS_BASE} 0 ${RAMOOPS_SIZE}
        "${FDTPUT}" -t x $T "$N" record-size ${RAMOOPS_RECORD}
        "${FDTPUT}" -t x $T "$N" console-size ${RAMOOPS_CONSOLE}
        "${FDTPUT}" -t x $T "$N" pmsg-size ${RAMOOPS_PMSG}
        bbnote "ramoops node injected into $dtb"

        S_NODE=/cont-splash-fb
        "${FDTPUT}" -c $T "$S_NODE"
        "${FDTPUT}" -t s $T "$S_NODE" compatible "qcom,cont-splash-fb"
        "${FDTPUT}" -t x $T "$S_NODE" reg 0 ${SW5100_SPLASH_BASE} 0 $FRAME
        "${FDTPUT}" -t u $T "$S_NODE" width ${SW5100_SPLASH_WIDTH}
        "${FDTPUT}" -t u $T "$S_NODE" height ${SW5100_SPLASH_HEIGHT}
        "${FDTPUT}" -t u $T "$S_NODE" stride $STRIDE
        "${FDTPUT}" -t s $T "$S_NODE" format "${SW5100_SPLASH_FORMAT}"
        bbnote "cont-splash-fb node injected into $dtb"

        for node in ${SW5100_DTB_DISABLE_NODES}; do
            "${FDTPUT}" -t s $T "$node" status disabled
            bbnote "$node disabled in $dtb"
        done
        cat $T >> ${WORKDIR}/dtb-ramoops.dtb
    done

    # ─── Step 4: cpio + lz4 the vkb ramdisk ───
    ( cd ${WORKDIR}/vkb_ramdisk && find . | sort | \
        cpio -o -H newc --owner root:root 2>/dev/null ) > ${WORKDIR}/vkb_rd.cpio
    lz4 -l -9 -f ${WORKDIR}/vkb_rd.cpio ${WORKDIR}/vkb_rd.lz4

    MKBOOTIMG=${STAGING_BINDIR_NATIVE}/mkbootimg

    # ─── Step 5: mkbootimg vendor_kernel_boot.img (v4) ───
    "${MKBOOTIMG}" \
        --header_version 4 --pagesize ${MKBOOTIMG_PAGESIZE} \
        --vendor_boot ${WORKDIR}/vendor_kernel_boot.img \
        --vendor_ramdisk ${WORKDIR}/vkb_rd.lz4 \
        --dtb ${WORKDIR}/dtb-ramoops.dtb \
        --base ${MKBOOTIMG_BASE} \
        --kernel_offset ${MKBOOTIMG_KERNEL_OFFSET} \
        --ramdisk_offset ${MKBOOTIMG_RAMDISK_OFFSET} \
        --tags_offset ${MKBOOTIMG_TAGS_OFFSET} \
        --dtb_offset ${MKBOOTIMG_DTB_OFFSET} \
        --vendor_cmdline ''

    # ─── Step 6: mkbootimg boot.img (v4): our kernel + empty ramdisk ───
    if [ ! -f "${SW5100_KERNEL_IMAGE}" ]; then
        bbfatal "Kernel Image not at ${SW5100_KERNEL_IMAGE}"
    fi
    : > ${WORKDIR}/empty_kernel
    : > ${WORKDIR}/empty_ramdisk
    "${MKBOOTIMG}" \
        --header_version 4 \
        --kernel "${SW5100_KERNEL_IMAGE}" \
        --ramdisk ${WORKDIR}/empty_ramdisk \
        --cmdline '' \
        -o ${WORKDIR}/boot.img

    # ─── Step 7: mkbootimg init_boot.img (v4): asteroid initramfs as lz4 ───
    CPIO_GZ=$(ls -t ${DEPLOY_DIR_IMAGE}/initramfs-android-image-${MACHINE}-*.cpio.gz 2>/dev/null | grep -v debug | head -1)
    if [ -z "$CPIO_GZ" ] || [ ! -f "$CPIO_GZ" ]; then
        CPIO_GZ=${DEPLOY_DIR_IMAGE}/initramfs-android-image-${MACHINE}.cpio.gz
    fi
    if [ ! -f "$CPIO_GZ" ]; then
        bbfatal "initramfs-android-image cpio.gz not found in ${DEPLOY_DIR_IMAGE}"
    fi
    gunzip -c "$CPIO_GZ" | lz4 -l -9 > ${WORKDIR}/init_boot_rd.lz4
    "${MKBOOTIMG}" \
        --header_version 4 \
        --kernel ${WORKDIR}/empty_kernel \
        --ramdisk ${WORKDIR}/init_boot_rd.lz4 \
        --cmdline '' \
        -o ${WORKDIR}/init_boot.img

    # ─── Step 8: size-cap sanity check ───
    check_cap() {
        local f=$1 cap=$2
        local sz=$(stat -c%s "$f")
        if [ "$sz" -gt "$cap" ]; then
            bbfatal "$(basename $f) is ${sz}B > cap ${cap}B"
        fi
        bbnote "$(basename $f): ${sz}B (cap ${cap}B) OK"
    }
    check_cap ${WORKDIR}/boot.img                ${BOOT_IMG_CAP}
    check_cap ${WORKDIR}/vendor_kernel_boot.img  ${VENDOR_KERNEL_BOOT_IMG_CAP}
    check_cap ${WORKDIR}/init_boot.img           ${INIT_BOOT_IMG_CAP}
}

do_deploy() {
    install -d ${DEPLOYDIR}
    for f in boot.img vendor_kernel_boot.img init_boot.img; do
        install -m 0644 ${WORKDIR}/$f ${DEPLOYDIR}/$f
    done
    ( cd ${DEPLOYDIR} && sha256sum boot.img vendor_kernel_boot.img init_boot.img > SHA256SUMS-${MACHINE} )
    bbnote "Boot artifacts deployed: ${DEPLOYDIR}/{boot,vendor_kernel_boot,init_boot}.img"
}
addtask deploy after do_compile before do_build
