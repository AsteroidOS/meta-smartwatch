# sol's host libhybris runs against the Halium A13 system mounted at
# /android/hybris (see sw5100-lxc-android.bbappend), with sol's A14 vendor.
#
# libhybris-skip-bionic-property-init-without-area.patch: see the patch.
FILESEXTRAPATHS:prepend:sol := "${THISDIR}/libhybris:"
SRC_URI:append:sol = " file://libhybris-skip-bionic-property-init-without-area.patch"

# Library search path for the hybris linker.
#
# /system/lib before /vendor/lib: for a library shipped in both, vendor's older
# VNDK copy would otherwise win. On sol that broke the launcher:
#     cannot locate symbol "_ZN7android26openDeclaredPassthroughHalERKNS_8String16ES2_i"
#     referenced by "libbinder_ndk.so"
# (libbinder.so from /vendor/lib, libbinder_ndk.so from /system/lib). /system/lib
# first fixes the whole class; vendor still wins for what system lacks.
#
# /apex/com.android.runtime/lib/bionic: bionic lives in an APEX, bound by
#   hybris-apex.service; /system/lib/libc.so is only a symlink into it.
# /vendor/lib/egl: the Adreno EGL driver dlopens eglSubDriverAndroid.so from here.
# /vendor/lib/hw: passthrough HALs, including the gralloc4 mapper.
# /usr/libexec/hal-droid/system/lib: empty on sol (no android-system), kept last.
#
# asteroid-launcher sets its own HYBRIS_LD_LIBRARY_PATH (20-device.conf). This
# default covers sensorfwd, ngfd and bluebinder.
SW5100_HYBRIS_LD_LIBRARY_PATH:sol = "/android/hybris/system/lib:/system/lib:/vendor/lib:/vendor/lib/egl:/vendor/lib/hw:/apex/com.android.runtime/lib/bionic:/usr/libexec/hal-droid/system/lib"
