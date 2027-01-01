# PREEMPT_RT is part of mainline Linux since 6.12, so no out-of-tree RT patch
# is needed any more. It is available on arm64 only (32-bit ARM has no
# ARCH_SUPPORTS_RT), so it applies to 64-bit machines such as
# raspberrypi4-64, raspberrypi5 and raspberrypi3-64.
# Set GEOPHONE_KERNEL_RT = "0" in local.conf to build the stock kernel.
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

GEOPHONE_KERNEL_RT ??= "1"

SRC_URI:append:aarch64 = "${@oe.utils.conditional('GEOPHONE_KERNEL_RT', '1', ' file://preempt-rt.cfg', '', d)}"

# RAUC A/B updates (docs/ota.md): kernel options for verity bundles and the watchdog.
SRC_URI:append = " file://rauc.cfg"

# RTC: system clock from rtc0 at boot, written back while synchronised (docs/rtc.md).
SRC_URI:append = " file://rtc.cfg"
