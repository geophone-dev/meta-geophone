SUMMARY = "PAS node configuration: GNSS time keeping and the ADS1263 kernel driver"
DESCRIPTION = "gpsd reads NMEA from the GNSS receiver (USB or UART0), chrony takes the time \
of day from gpsd and, with a PPS wire, the second edge from /dev/pps0; with the ADS1263 \
kernel driver its modules are loaded at boot. Same setup as setup-pi.sh in geophone-node \
(tools/pi-soak). Options and pins: kas/pas-node.yml."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = " \
    file://chrony-gnss-pps.conf \
    file://chrony-gnss-nmea.conf \
    file://60-geophone-gnss.rules \
    file://gpsd-gnss-usb.conf \
    file://geophone-iio.conf \
"

S = "${UNPACKDIR}"

# Set by kas/pas-node.yml; these defaults match it.
GEOPHONE_GNSS ??= "usb"
GEOPHONE_PPS ??= "1"
GEOPHONE_ADC_DRIVER ??= "iio"
GEOPHONE_GNSS_BAUD ??= "9600"

inherit update-alternatives

# Depends on the machine configuration (kas/pas-node.yml) and on kernel module packages.
PACKAGE_ARCH = "${MACHINE_ARCH}"

python () {
    for var, ok in (("GEOPHONE_GNSS", ("usb", "uart")), ("GEOPHONE_PPS", ("0", "1")),
                    ("GEOPHONE_ADC_DRIVER", ("iio", "spidev"))):
        if d.getVar(var) not in ok:
            bb.fatal("%s = \"%s\": expected one of %s" % (var, d.getVar(var), ", ".join(ok)))
}

do_install() {
    install -d ${D}${sysconfdir}/chrony/conf.d ${D}${sysconfdir}/default

    if [ "${GEOPHONE_GNSS}" = usb ]; then
        dev=/dev/gnss-usb
        install -d ${D}${nonarch_base_libdir}/udev/rules.d ${D}${sysconfdir}/systemd/system/gpsd.service.d
        install -m 0644 ${UNPACKDIR}/60-geophone-gnss.rules ${D}${nonarch_base_libdir}/udev/rules.d/
        install -m 0644 ${UNPACKDIR}/gpsd-gnss-usb.conf \
            ${D}${sysconfdir}/systemd/system/gpsd.service.d/geophone-gnss-usb.conf
    else
        dev=/dev/serial0
    fi

    if [ "${GEOPHONE_PPS}" = 1 ]; then
        devs="$dev /dev/pps0"
        install -m 0644 ${UNPACKDIR}/chrony-gnss-pps.conf ${D}${sysconfdir}/chrony/conf.d/geophone-gnss.conf
    else
        devs="$dev"
        install -m 0644 ${UNPACKDIR}/chrony-gnss-nmea.conf ${D}${sysconfdir}/chrony/conf.d/geophone-gnss.conf
    fi

    cat > ${D}${sysconfdir}/default/gpsd.pas-node <<EOT
# PAS node (pas-node-conf): GNSS on ${GEOPHONE_GNSS}, PPS ${GEOPHONE_PPS}
START_DAEMON="true"
USBAUTO="false"
DEVICES="$devs"
GPSD_OPTIONS="-n -s ${GEOPHONE_GNSS_BAUD}"
GPSD_SOCKET="/var/run/gpsd.sock"
EOT

    # gpsd itself only enables its socket, so it would start only when a client
    # connects and chrony would never get NMEA. Start it at boot.
    install -d ${D}${sysconfdir}/systemd/system/multi-user.target.wants
    ln -sf ${systemd_system_unitdir}/gpsd.service \
        ${D}${sysconfdir}/systemd/system/multi-user.target.wants/gpsd.service

    # chronyd stops if /dev/pps0 is missing when it starts: load pps-gpio early instead
    # of waiting for udev coldplug.
    if [ "${GEOPHONE_PPS}" = 1 ]; then
        install -d ${D}${sysconfdir}/modules-load.d
        echo pps-gpio > ${D}${sysconfdir}/modules-load.d/geophone-pps.conf
    fi

    if [ "${GEOPHONE_ADC_DRIVER}" = iio ]; then
        # The driver and the hrtimer trigger that geod --adc iio configures via configfs.
        install -d ${D}${sysconfdir}/modules-load.d
        install -m 0644 ${UNPACKDIR}/geophone-iio.conf ${D}${sysconfdir}/modules-load.d/
    fi
}

FILES:${PN} += "${nonarch_base_libdir}/udev/rules.d"

# Takes /etc/default/gpsd over from gpsd's own defaults (priority 10).
ALTERNATIVE:${PN} = "gpsd-defaults"
ALTERNATIVE_LINK_NAME[gpsd-defaults] = "${sysconfdir}/default/gpsd"
ALTERNATIVE_TARGET[gpsd-defaults] = "${sysconfdir}/default/gpsd.pas-node"
ALTERNATIVE_PRIORITY[gpsd-defaults] = "20"

RDEPENDS:${PN} = "chrony chronyc gpsd gps-utils pps-tools \
    ${@bb.utils.contains('GEOPHONE_GNSS', 'usb', 'kernel-module-cdc-acm kernel-module-cp210x kernel-module-pl2303 kernel-module-ch341 kernel-module-ftdi-sio', '', d)} \
    ${@'kernel-module-pps-gpio' if d.getVar('GEOPHONE_PPS') == '1' else ''} \
    ${@bb.utils.contains('GEOPHONE_ADC_DRIVER', 'iio', 'geophone-kernel-modules kernel-module-iio-trig-hrtimer', '', d)} \
"
