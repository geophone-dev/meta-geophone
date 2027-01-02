SUMMARY = "PAS node configuration: GNSS time keeping, RTC and the ADS1263 kernel driver"
DESCRIPTION = "gpsd reads NMEA from the GNSS receiver (USB or UART0), chrony takes the time \
of day from gpsd and, with a PPS wire, the second edge from /dev/pps0; with the ADS1263 \
kernel driver its modules are loaded at boot. With an RTC on I2C its driver is loaded \
early (the Pi 5 / CM5 onboard RTC is built in), the kernel sets the clock from it and chrony (rtcsync) keeps it right (docs/rtc.md). \
Same setup as setup-pi.sh in geophone-node (tools/pi-soak). Options and pins: kas/pas-node.yml."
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
GEOPHONE_RTC ??= "ds3231"
GEOPHONE_RTC_BUS ??= "i2c1"

# i2c-rtc overlay parameter (GEOPHONE_RTC) -> kernel module that drives the chip.
# Only chips whose driver bcm2711_defconfig (Pi 3-64, Pi 4, CM4), bcm2712_defconfig
# (Pi 5, CM5) and bcm2709_defconfig (32-bit Pi 3) build as a module; add more here.
# "rpi" is the onboard RTC of the Pi 5 / CM5 (rtc-rpi, built into the kernel).
GEOPHONE_RTC_MODULES = "ds1307:rtc-ds1307 ds1339:rtc-ds1307 ds1340:rtc-ds1307 \
    ds3231:rtc-ds1307 mcp7940x:rtc-ds1307 mcp7941x:rtc-ds1307 \
    pcf8523:rtc-pcf8523 pcf8563:rtc-pcf8563 pcf85063:rtc-pcf85063 pcf85063a:rtc-pcf85063 \
    pcf2127:rtc-pcf2127 pcf2129:rtc-pcf2127 pcf2131:rtc-pcf2127 \
    rv3028:rtc-rv3028 rv3032:rtc-rv3032 rv8803:rtc-rv8803 abx80x:rtc-abx80x"

def geophone_rtc_module(d):
    rtc = d.getVar('GEOPHONE_RTC')
    if rtc in ('none', 'rpi'):
        return ''
    return dict(e.split(':') for e in d.getVar('GEOPHONE_RTC_MODULES').split()).get(rtc, '')

GEOPHONE_RTC_MODULE = "${@geophone_rtc_module(d)}"

# I2C controller drivers for the RTC bus. I2C1 on the 40-pin header is a BCM2835 I2C
# block on the Pi 3/4/Zero 2 W/CM4 and a DesignWare block in RP1 on the Pi 5/CM5. The
# CSI/DSI bus is I2C0 behind a pin mux on the BCM2711 (i2c-10) and a DesignWare block in
# RP1 on the BCM2712 as well.
GEOPHONE_RTC_I2C_MODULES = "${@{'i2c1': 'i2c-bcm2835', 'i2c_csi_dsi': 'i2c-bcm2835 i2c-mux-pinctrl'}.get(d.getVar('GEOPHONE_RTC_BUS'), '')}"
GEOPHONE_RTC_I2C_MODULES:raspberrypi5 = "i2c-designware-platform"
# UART0 (GPIO14/15). On the Pi 5 / CM5 newer udev rules may point serial0 at the console
# UART instead, so name the device.
GEOPHONE_GNSS_UART_DEV = "/dev/serial0"
GEOPHONE_GNSS_UART_DEV:raspberrypi5 = "/dev/ttyAMA0"
GEOPHONE_HAS_RPI_RTC = "0"
GEOPHONE_HAS_RPI_RTC:raspberrypi5 = "1"

inherit update-alternatives

# Depends on the machine configuration (kas/pas-node.yml) and on kernel module packages.
PACKAGE_ARCH = "${MACHINE_ARCH}"

python () {
    for var, ok in (("GEOPHONE_GNSS", ("usb", "uart")), ("GEOPHONE_PPS", ("0", "1")),
                    ("GEOPHONE_ADC_DRIVER", ("iio", "spidev"))):
        if d.getVar(var) not in ok:
            bb.fatal("%s = \"%s\": expected one of %s" % (var, d.getVar(var), ", ".join(ok)))
    rtc = d.getVar("GEOPHONE_RTC")
    if rtc == "rpi":
        if d.getVar("GEOPHONE_HAS_RPI_RTC") != "1":
            bb.fatal("GEOPHONE_RTC = \"rpi\": only a Pi 5 or CM5 has an onboard RTC (MACHINE %s)" % d.getVar("MACHINE"))
    elif rtc != "none" and not d.getVar("GEOPHONE_RTC_MODULE"):
        bb.fatal("GEOPHONE_RTC = \"%s\": expected \"none\", \"rpi\" or one of %s" % (rtc,
                 ", ".join(e.split(":")[0] for e in d.getVar("GEOPHONE_RTC_MODULES").split())))
    if d.getVar("GEOPHONE_RTC_BUS") not in ("i2c1", "i2c_csi_dsi"):
        bb.fatal("GEOPHONE_RTC_BUS = \"%s\": expected one of i2c1, i2c_csi_dsi" % d.getVar("GEOPHONE_RTC_BUS"))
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
        dev=${GEOPHONE_GNSS_UART_DEV}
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

    if [ -n "${GEOPHONE_RTC_MODULE}" ]; then
        # Load the I2C controller and the RTC driver in systemd-modules-load, before
        # sysinit.target, instead of waiting for udev coldplug: the chip registers as rtc0
        # and the kernel sets the system clock from it (CONFIG_RTC_HCTOSYS) before chronyd
        # and geod start. Without the module on the bus the probe fails with a log line and
        # boot goes on as without an RTC. chrony's "rtcsync" (in the stock chrony.conf) lets
        # the kernel write the synchronised time back to the RTC every 11 minutes.
        install -d ${D}${sysconfdir}/modules-load.d
        printf '# RTC %s on %s (pas-node-conf, docs/rtc.md)\n' "${GEOPHONE_RTC}" "${GEOPHONE_RTC_BUS}" \
            > ${D}${sysconfdir}/modules-load.d/geophone-rtc.conf
        for m in ${GEOPHONE_RTC_I2C_MODULES} ${GEOPHONE_RTC_MODULE}; do
            echo $m >> ${D}${sysconfdir}/modules-load.d/geophone-rtc.conf
        done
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
    ${@' '.join('kernel-module-' + m for m in (d.getVar('GEOPHONE_RTC_I2C_MODULES') + ' ' + d.getVar('GEOPHONE_RTC_MODULE')).split()) + ' util-linux-hwclock' if d.getVar('GEOPHONE_RTC_MODULE') else ''} \
    ${@'util-linux-hwclock' if d.getVar('GEOPHONE_RTC') == 'rpi' else ''} \
"
