SUMMARY = "Time keeping for the PAS node: GNSS on UART0 and PPS on GPIO8"
DESCRIPTION = "gpsd reads NMEA from the GNSS module on /dev/serial0, chrony takes the \
time of day from gpsd and the second edge from /dev/pps0. Same setup as \
setup-pi.sh in geophone-node (tools/pi-soak). The pins are set by kas/pas-node.yml."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = " \
    file://geophone-gnss.conf \
    file://gpsd.pas-node \
"

S = "${UNPACKDIR}"

inherit allarch update-alternatives

do_install() {
    install -d ${D}${sysconfdir}/chrony/conf.d ${D}${sysconfdir}/default
    install -m 0644 ${UNPACKDIR}/geophone-gnss.conf ${D}${sysconfdir}/chrony/conf.d/
    install -m 0644 ${UNPACKDIR}/gpsd.pas-node ${D}${sysconfdir}/default/gpsd.pas-node
}

# Takes /etc/default/gpsd over from gpsd's own defaults (priority 10).
ALTERNATIVE:${PN} = "gpsd-defaults"
ALTERNATIVE_LINK_NAME[gpsd-defaults] = "${sysconfdir}/default/gpsd"
ALTERNATIVE_TARGET[gpsd-defaults] = "${sysconfdir}/default/gpsd.pas-node"
ALTERNATIVE_PRIORITY[gpsd-defaults] = "20"

RDEPENDS:${PN} = "chrony chronyc gpsd gps-utils pps-tools"
