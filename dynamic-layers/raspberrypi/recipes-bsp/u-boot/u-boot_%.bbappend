FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

# Set to "1" (kas/pas-node.yml) when the UART carries a GNSS module, not a console.
GEOPHONE_UBOOT_NO_AUTOBOOT_STOP ??= "0"
SRC_URI:append = "${@oe.utils.conditional('GEOPHONE_UBOOT_NO_AUTOBOOT_STOP', '1', ' file://no-autoboot-stop.cfg', '', d)}"
