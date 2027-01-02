# Boot image recipe body for SW5100 (monaco) watches: boot.img,
# vendor_kernel_boot.img and init_boot.img. The device recipe requires this
# file and sets COMPATIBLE_MACHINE, its module manifest and base DTB
# (SW5100_VKB_MODULES, SW5100_VKB_BASE_DTBS, both in its SRC_URI), the panel
# size (SW5100_SPLASH_WIDTH, SW5100_SPLASH_HEIGHT) and the kernel artifact
# paths (SW5100_KERNEL_PKGDIR, SW5100_KERNEL_IMAGE, SW5100_KERNEL_SYMVERS,
# KMODVER).

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

SRC_URI = "file://sw5100-vkb-assemble.py"
S = "${UNPACKDIR}"

SW5100_VKB_MODULES ??= ""
SW5100_VKB_BASE_DTBS ??= ""
SW5100_SPLASH_WIDTH ??= ""
SW5100_SPLASH_HEIGHT ??= ""

# ─── Optional per-machine hooks. Defaults reproduce the original behaviour
#     (ramoops + cont-splash-fb injected into the base DTB, lz4 ramdisks, no
#     overlay, no bootconfig, empty vendor cmdline); a machine recipe can
#     override any of them without forking the whole recipe body. ───
# dtbo applied with fdtoverlay to every base DTB (variant/panel overlay).
SW5100_VKB_OVERLAY      ??= ""
# Inject the ramoops@61F00000 / /cont-splash-fb nodes. Machines whose stock
# base DTB already carries them (or carries them at another address) set 0.
SW5100_VKB_INJECT_NODES  ??= "1"
SW5100_VKB_INJECT_SPLASH ??= "1"
# Explicit size of the splash region (empty = width*height*4 rounded to 4 KiB).
SW5100_SPLASH_FRAME ??= ""
# Optional bootconfig file passed as --vendor_bootconfig.
SW5100_VKB_BOOTCONFIG   ??= ""
# Optional --vendor_cmdline.
SW5100_VENDOR_CMDLINE   ??= ""
# Optional shell function names called as <fn> <dtb> for extra fdtput fixups:
# SW5100_VKB_DTB_EDIT runs before the overlay, SW5100_VKB_DTB_EDIT_POST after
# it (nodes the overlay adds can only be edited post-overlay).
SW5100_VKB_DTB_EDIT      ??= ""
SW5100_VKB_DTB_EDIT_POST ??= ""
# Ramdisk compressors: lz4 (default) or gzip.
SW5100_VKB_RD_COMPRESS  ??= "lz4"
SW5100_INIT_RD_COMPRESS ??= "lz4"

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
    python3 ${S}/sw5100-vkb-assemble.py \
        --manifest      ${S}/${SW5100_VKB_MODULES} \
        --kernel-pkgdir "${SW5100_KERNEL_PKGDIR}" \
        --techpack-dir  ${RECIPE_SYSROOT}${nonarch_base_libdir}/modules/${KMODVER}/vendor \
        --symvers       "${SW5100_KERNEL_SYMVERS}" \
        --static-dir    ${S}/static \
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
    FRAME=${SW5100_SPLASH_FRAME}
    [ -n "$FRAME" ] || FRAME=$(printf '0x%x' $(expr \( $STRIDE \* ${SW5100_SPLASH_HEIGHT} + 4095 \) / 4096 \* 4096))
    # Each base DTB gets the (optional) overlay and edit hook, then the
    # (optional) node injection; more than one are concatenated in order.
    : > ${WORKDIR}/dtb-ramoops.dtb
    FDTOVERLAY=${STAGING_BINDIR_NATIVE}/fdtoverlay
    for dtb in ${SW5100_VKB_BASE_DTBS}; do
        T=${WORKDIR}/dtb-edit.dtb
        cp ${S}/$dtb $T
        # Edit hook first, then the variant overlay: this is the order the
        # dace recipe has always used (fdtput fixups -> fdtoverlay -> node
        # injection), and the overlay may rely on the fixed-up nodes.
        if [ -n "${SW5100_VKB_DTB_EDIT}" ]; then
            ${SW5100_VKB_DTB_EDIT} $T
        fi
        if [ -n "${SW5100_VKB_OVERLAY}" ]; then
            [ -f ${S}/${SW5100_VKB_OVERLAY} ] || bbfatal "overlay ${SW5100_VKB_OVERLAY} not in SRC_URI"
            ${FDTOVERLAY} -i $T -o ${T}.ovl ${S}/${SW5100_VKB_OVERLAY}
            mv ${T}.ovl $T
            bbnote "$dtb: overlay ${SW5100_VKB_OVERLAY} applied"
        fi
        if [ -n "${SW5100_VKB_DTB_EDIT_POST}" ]; then
            ${SW5100_VKB_DTB_EDIT_POST} $T
        fi
        if [ "${SW5100_VKB_INJECT_NODES}" = "1" ]; then
            N=/reserved-memory/ramoops@61F00000
            "${FDTPUT}" -c $T "$N"
            "${FDTPUT}" -t s $T "$N" compatible ramoops
            "${FDTPUT}"      $T "$N" no-map
            "${FDTPUT}" -t x $T "$N" reg 0 ${RAMOOPS_BASE} 0 ${RAMOOPS_SIZE}
            "${FDTPUT}" -t x $T "$N" record-size ${RAMOOPS_RECORD}
            "${FDTPUT}" -t x $T "$N" console-size ${RAMOOPS_CONSOLE}
            "${FDTPUT}" -t x $T "$N" pmsg-size ${RAMOOPS_PMSG}
            bbnote "ramoops node injected into $dtb"
        fi
        if [ "${SW5100_VKB_INJECT_SPLASH}" = "1" ]; then
            S_NODE=/cont-splash-fb
            "${FDTPUT}" -c $T "$S_NODE"
            "${FDTPUT}" -t s $T "$S_NODE" compatible "qcom,cont-splash-fb"
            "${FDTPUT}" -t x $T "$S_NODE" reg 0 ${SW5100_SPLASH_BASE} 0 $FRAME
            "${FDTPUT}" -t u $T "$S_NODE" width ${SW5100_SPLASH_WIDTH}
            "${FDTPUT}" -t u $T "$S_NODE" height ${SW5100_SPLASH_HEIGHT}
            "${FDTPUT}" -t u $T "$S_NODE" stride $STRIDE
            "${FDTPUT}" -t s $T "$S_NODE" format "${SW5100_SPLASH_FORMAT}"
            bbnote "cont-splash-fb node injected into $dtb"
        fi
        cat $T >> ${WORKDIR}/dtb-ramoops.dtb
    done

    # ─── Step 4: cpio + lz4 the vkb ramdisk ───
    ( cd ${WORKDIR}/vkb_ramdisk && find . | sort | \
        cpio -o -H newc --owner root:root 2>/dev/null ) > ${WORKDIR}/vkb_rd.cpio
    case "${SW5100_VKB_RD_COMPRESS}" in
        gzip) gzip -9 -c ${WORKDIR}/vkb_rd.cpio > ${WORKDIR}/vkb_rd.gz
              VKB_RD=${WORKDIR}/vkb_rd.gz ;;
        lz4)  lz4 -l -9 -f ${WORKDIR}/vkb_rd.cpio ${WORKDIR}/vkb_rd.lz4
              VKB_RD=${WORKDIR}/vkb_rd.lz4 ;;
        *)    bbfatal "SW5100_VKB_RD_COMPRESS=${SW5100_VKB_RD_COMPRESS} unsupported" ;;
    esac

    MKBOOTIMG=${STAGING_BINDIR_NATIVE}/mkbootimg

    # --vendor_bootconfig only when the machine declares one: bitbake has no
    # ${VAR:+...} expansion, so the argument is assembled in shell.
    VKB_BOOTCFG=""
    if [ -n "${SW5100_VKB_BOOTCONFIG}" ]; then
        VKB_BOOTCFG="--vendor_bootconfig ${S}/${SW5100_VKB_BOOTCONFIG}"
    fi

    # ─── Step 5: mkbootimg vendor_kernel_boot.img (v4) ───
    "${MKBOOTIMG}" \
        --header_version 4 --pagesize ${MKBOOTIMG_PAGESIZE} \
        --vendor_boot ${WORKDIR}/vendor_kernel_boot.img \
        --vendor_ramdisk ${VKB_RD} \
        --dtb ${WORKDIR}/dtb-ramoops.dtb \
        --base ${MKBOOTIMG_BASE} \
        --kernel_offset ${MKBOOTIMG_KERNEL_OFFSET} \
        --ramdisk_offset ${MKBOOTIMG_RAMDISK_OFFSET} \
        --tags_offset ${MKBOOTIMG_TAGS_OFFSET} \
        --dtb_offset ${MKBOOTIMG_DTB_OFFSET} \
        $VKB_BOOTCFG \
        --vendor_cmdline '${SW5100_VENDOR_CMDLINE}'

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
    case "${SW5100_INIT_RD_COMPRESS}" in
        lz4)  gunzip -c "$CPIO_GZ" | lz4 -l -9 > ${WORKDIR}/init_boot_rd.lz4
              INIT_RD=${WORKDIR}/init_boot_rd.lz4 ;;
        gzip) gunzip -c "$CPIO_GZ" | gzip -9 > ${WORKDIR}/init_boot_rd.gz
              INIT_RD=${WORKDIR}/init_boot_rd.gz ;;
        *)    bbfatal "SW5100_INIT_RD_COMPRESS=${SW5100_INIT_RD_COMPRESS} unsupported" ;;
    esac
    "${MKBOOTIMG}" \
        --header_version 4 \
        --kernel ${WORKDIR}/empty_kernel \
        --ramdisk ${INIT_RD} \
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
