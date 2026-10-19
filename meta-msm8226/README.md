# meta-msm8226

Shared support for Qualcomm MSM8226 / APQ8026 (Snapdragon 400) smartwatches
running a **mainline-based kernel** instead of the per-device Android 3.10
trees. One kernel recipe serves every `<device>-mainline` machine; device
layers only contribute a machine config, a device tree and their firmware.

Kernel: https://github.com/z3ntu/linux (msm8226-mainline work by Luca Weiss),
plus the patches in `recipes-kernel/linux/linux-msm8226-mainline/`
(generated DRM panel drivers, display fixes and device-tree additions for
AsteroidOS watches).

## Machines

| machine | watch | state |
|---|---|---|
| sparrow-mainline | ASUS ZenWatch 2 WI501Q | reference device: display, GPU (freedreno), touch, WLAN, BT, ADSP, battery gauge and charger, sensor hub (accelerometer, gyroscope, steps, tilt-to-wake), vibration, USB console and SSH |

The other msm8226 watches (wren, lenok, bass, anthias, dory, sturgeon, smelt)
and the MSM8926 nemo follow once their device trees have been tested on
hardware.

## Adding a device

1. In `meta-<device>/conf/machine/<device>-mainline.conf`:

       require conf/machine/include/msm8226-mainline.inc
       KERNEL_DEVICETREE = "qcom/qcom-apq8026-<vendor>-<device>.dtb"
       MKBOOTIMG_BOARD = "<device>"
       INITRAMFS_SDCARD_PARTITION = "mmcblk0pNN"   # the userdata partition
       KMS_OUTPUT_MODE = "320x320"                  # panel resolution

       MACHINE_ESSENTIAL_EXTRA_RDEPENDS += "<device>-firmware"

   `MACHINE_DISPLAY_ROUND` and friends work as on the hybris machines.
   `MKBOOTIMG_ARGS` defaults to the usual msm8226 offsets; override if the
   stock boot.img differs.

2. If the device tree is not upstream yet, add it as a patch to the kernel
   recipe. Panel drivers are generated from the downstream DTS with
   linux-mdss-dsi-panel-driver-generator and live in
   `drivers/gpu/drm/panel/msm8226-generated/`.

3. Ship the WiFi/BT (brcmfmac43430 + .hcd) and ADSP firmware from the stock
   /system image as `<device>-firmware` (see meta-sparrow for an example).
   hci_uart and the ADSP remoteproc are modules because they request their
   firmware at probe time; built in, that happens in the initramfs where
   /lib/firmware is empty.

Machine overrides: every mainline machine gets the `msm8226-mainline`
override, which the bbappends in this layer key on.

## Kernel patches, knobs and bring-up aids

`recipes-kernel/linux/linux-msm8226-mainline/00NN-*.patch` on top of z3ntu's
tree, all `Upstream-Status: Pending` and worth sending upstream once more
devices confirm them:

- display: MDSS secure-config restore on resume (0003: every power collapse
  of the MDSS GDSC drops the TrustZone configuration of the block and the
  next register access aborts), command-mode tearcheck at the panel refresh
  rate (0004), DSI command DMA vs frame serialisation for DSI 6G v1.1
  (0005, 0009, 0010), three SMP blocks per pipe (0008), panel TE routed
  through the new `mdp_vsync` pin function (0011, 0013), stale hwpipe
  references after suspend/resume (0015: without it the kernel never
  suspends a second time)
- GPU: no purge of VRAM carveout objects (0006), 64-bit clock divide (0007)
- input: IT7260 level-triggered IRQ (0016: with an edge trigger a second
  packet arriving during the read leaves INT low and touch dies) and resume
  out of the tap-only "ambient" mode (0017: after the first suspend the UI
  only ever got taps); the controller is deaf on I2C once in low power mode
  and only a touch or a reset wakes it, so the driver pulses the reset line
  (DT `reset-gpios`, 0019) on resume and at probe instead of stalling 30 s
  on a NACKing chip (0018); its rails L19/LVS1 were left off by the
  bootloader, so the driver enables vdd/vddio itself and the sparrow DT
  names them (0020, 0021)
- WLAN: sparrow uses in-band SDIO interrupts, no host-wake GPIO (0022: with
  the bogus host-wake line brcmfmac disabled the in-band interrupt and the
  dongle never answered), and the card stays powered in suspend (0023:
  otherwise the firmware is lost and brcmfmac is dead after the first
  resume)
- crash logs / remote reboot: ramoops region in the sparrow DT (0024), warm
  reset armed at boot with `reboot=warm` (0025), PON reason log (0026); see
  below
- battery: VBAT_SNS scaling in the PMIC ADC (0028) and an OCV-table capacity
  in generic-adc-battery (0029, 0030); the sparrow DT describes the cell
  (0027) since the PM8226 coulomb counter has no mainline driver
- charging: generic-adc-battery takes the status the SMBB charger reports
  (0031) so mce sees Charging/Full; the PM8226 IADC driver reported the
  battery current in amperes (always 0) and wrapped discharge currents
  (0032), sparrow feeds its external 10 mOhm sense channel to the fuel
  gauge as current_now (0033)
- sensors: `pni_sentral` IIO driver for the PNI SENtral / EM7184 sensor hub
  (0034, module, firmware `em7184.fw` from the stock image) and its sparrow
  node (0035, sensors supplied by L19/LVS1 which the bootloader leaves off):
  accel/gyro raw + buffer (magnetometer channels only when the hub reports
  one; the ZenWatch 2 has none), step counter, wrist tilt and significant
  motion as input events
- cpuidle: the cores only WFI. A `qcom,idle-state-spc` idle state copied
  from msm8974 hangs sparrow hard (no USB, no panic, no warm reset) within
  seconds of boot, so it is not in the tree; power collapse needs debugging
  with a UART or the PMIC watchdog first

Module parameters used from `MKBOOTIMG_CMDLINE` while bringing a device up:
`msm.tearcheck_height=65520` (pingpong waits for the panel TE only; 0 =
counter at vtotal), `panel_asus_sparrow_rm69032.bl_lpm=1` / `.no_bl=1`
(brightness writes in LP mode / dropped), `msm.dsi_dma_count` and
`msm.dsi_dma_tail_waits` (read-only counters). The defconfig turns oopses,
hung tasks and soft lockups into a panic; hci_uart and the ADSP remoteproc
are modules because they request firmware at probe time (built in, that
happens in the initramfs).

The only console is the USB gadget, which does not exist before userspace:
`console=ttyGS0` in the shared command line puts the kernel log on the USB
ACM port once usb-moded has created it, and `systemd-serialgetty` logs root
in on that port without a password (bring-up aid, to be dropped or gated on
a developer-mode setting before these machines ship).

### Crash logs and remote reboots

A kernel that dies during boot is silent, so `MSM8226_CMDLINE_BASE` in
`msm8226-mainline.inc` carries:

- `reboot=warm`: the PMIC PS_HOLD reset keeps DDR and IMEM. That makes
  `systemctl reboot --reboot-argument=bootloader` land in lk2nd/LK fastboot
  (IMEM reboot-mode cookie, already described in `qcom-msm8226.dtsi`), so a
  test kernel can be `fastboot boot`ed from the desk without touching the
  watch; patch 0025 arms the same reset type at pwrkey probe so a panic
  (`emergency_restart()` skips the reboot notifiers) resets the same way.
- `panic=10`: a crashed kernel reboots instead of sitting dark. The persisted
  kernel in the boot partition must therefore be a known-good one (test new
  kernels with `fastboot boot` first), or a crash becomes a reboot loop.
- a `ramoops` reserved-memory region (patch 0024, last MiB of RAM) with
  `CONFIG_PSTORE_RAM`: the console log and oops of the previous boot come
  back as `console-ramoops-0`, `dmesg-ramoops-0` and `pmsg-ramoops-0`.
  systemd built with its `pstore` PACKAGECONFIG (meta-asteroid) mounts
  `/sys/fs/pstore` and archives the records under
  `/var/lib/systemd/pstore/` at every boot. The bootloader adds `quiet` to
  the command line, so the console zone only holds warnings and errors
  unless the log level is raised.
- patch 0026 logs the PMIC's power-on, warm-reset and power-off reasons at
  boot: the one place that says whether the previous life ended in a warm
  reset (ramoops intact), a hard reset, a watchdog bite, a power key hold
  or an under-voltage power-off.
- `systemd-conf`: `10-hw-watchdog.conf` makes systemd pet the APSS watchdog
  (`RuntimeWatchdogSec=30`), so a hung kernel resets into lk2nd (and leaves a
  ramoops record) instead of staying dark until a 10 s power-key hold. The
  qcom-wdt driver stops the watchdog across suspend.

Limits: a kernel that died in a PMIC child driver probe left nothing in
ramoops because the PMIC performed a power-off rather than the armed warm
reset, so RAM was lost. Probe-time crashes are therefore still best bisected
with `fastboot boot` images from a working kernel; crashes after boot
(tested with `echo c > /proc/sysrq-trigger`) do leave all three records.

## Userspace bits

- `asteroid-launcher-configs`: eglfs_kms setup (`20-device.conf`, `kms.json`
  from `KMS_OUTPUT_NAME`/`KMS_OUTPUT_MODE`); `QT_QPA_EGLFS_DISABLE_INPUT=1`
  because the launcher already loads evdevtouch.
- `mce`: no ALS filter module (there is no ambient light sensor; with the
  module loaded mce dims the display to 7/255); `60-battery-udev-msm8226.ini`
  hides the status-only `smbb-bif` battery device so the level comes from the
  voltage-based `fuel-gauge` device;
  `61-autosuspend-policy-msm8226.conf` sets the autosuspend policy to
  "disabled while charging" (3) so a watch on its charger stays reachable
  over USB/WiFi while s2idle is being brought up (builtin-gconf only reads
  `/etc/mce/[0-9][0-9]*.conf` overrides).
- `mesa`: gallium freedreno for the Adreno 305, built with
  `-Dlegacy-wayland=bind-wayland-display` because the Qt wayland compositor
  shares client buffers through wl_drm (without it every app silently
  renders on softpipe).
- `usb-moded`: developer mode over CDC ECM (works with macOS and Linux
  hosts without a driver) on the shared configfs stack, cable state forced
  to connected until charger detection is wired up.
- `ngfd`: the PMIC vibrator is an FF_RUMBLE-only ff-memless device, so
  `50-ffmemless.ini` redefines every effect as a rumble (periodic effects
  would be rejected) and the droid-vibrator plugin is dropped.
- `sensorfw`: `primaryuse.conf` points the accelerometer, gyroscope and
  magnetometer adaptors at the IIO device `sentral` (iiosensorsadaptor).
  No IIO adaptor exists yet for the step counter. Tilt-to-wake does not go
  through sensorfw: the `pni_sentral` driver reports the hub's wrist-tilt
  gesture as `KEY_WAKEUP` on its "SENtral gestures" input device and mce
  unblanks on it (works when the watch is worn; the hub's algorithm does not
  trigger on a watch handled on a desk).
- `busybox`: `ifconfig` applet enabled; usb-moded configures the developer
  mode interface with it, without it usb0 stays down (no SSH over USB).
- `asteroid-initramfs-scripts`: `machine.conf` generated from
  `INITRAMFS_SDCARD_PARTITION`, debug gadget over ECM + telnet.
- Display off relies on asteroid-launcher calling
  `QPlatformScreen::setPowerState()` (DRM DPMS) when mce blanks: plain eglfs
  ignores the hwcomposer-only "DisplayOff" native resource.
