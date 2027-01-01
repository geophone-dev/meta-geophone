# PREEMPT_RT is part of mainline Linux since 6.12, so no out-of-tree RT patch
# is needed any more. Set GEOPHONE_KERNEL_RT = "0" in local.conf to build the
# stock (non-RT) Raspberry Pi kernel.
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

GEOPHONE_KERNEL_RT ??= "1"

SRC_URI:append = "${@oe.utils.conditional('GEOPHONE_KERNEL_RT', '1', ' file://preempt-rt.cfg', '', d)}"
