DESCRIPTION = "Network UPS Tools is a collection of programs which provide a common interface \
                for monitoring and administering UPS, PDU and SCD hardware"
SECTION = "devel"
LICENSE = "GPL-2.0-or-later"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-2.0-or-later;md5=fed54355545ffd980b814dab4a3b312c"

DEPENDS += "python3 \
            python3-native \ 
            asciidoc-native \
            i2c-tools \
            "

SRCREV = "e451a97bc7265deafa35fd54a8213e73b1074b4f"
SRC_URI = "git://github.com/networkupstools/nut.git;protocol=https;branch=master \
            file://ups.conf \
            file://upsd.conf \
            file://upsd.users \
            file://upsmon.conf \
            "

inherit autotools systemd

# We have to force ax_cv__printf_string_null=yes and ac_cv_func_strstr=yes 
# to avoid crosscompilation issues
EXTRA_OECONF:append = "ax_cv__printf_string_null=yes \
                        ac_cv_func_strstr=yes \
                        --with-linux_i2c=yes \
                        --with-udev-dir=${nonarch_base_libdir}/udev \
                        --with-hotplug-dir=no \
                        --with-devd-dir=no \
                        --with-solaris-smf=no \
                        --with-solaris-pkg-svr4=no \ 
                        --with-solaris-pkg-ips=no \
                        -with-systemdsystemunitdir=${systemd_system_unitdir} \
                        --with-user=root \
                        --with-group=root \
                " 

INSANE_SKIP += "configure-unsafe"

do_configure:prepend() {
    ( cd ${S}; ./autogen.sh )
}

do_install:append() {
    rm -v ${D}${sysconfdir}/*.sample
    rm -rf ${D}/usr/local

    install -m 0644 ${UNPACKDIR}/ups.conf ${D}${sysconfdir}/ups.conf
    install -m 0644 ${UNPACKDIR}/upsd.conf ${D}${sysconfdir}/upsd.conf
    install -m 0644 ${UNPACKDIR}/upsd.users ${D}${sysconfdir}/upsd.users
    install -m 0644 ${UNPACKDIR}/upsmon.conf ${D}${sysconfdir}/upsmon.conf

    install -d ${D}/var/state/ups/
}

# nut-driver@.service is a template: nut-driver-enumerator creates its instances.
SYSTEMD_SERVICE:${PN} = " \
        nut-server.service \
        nut-monitor.service \
        nut-driver.target \
        nut-driver-enumerator.service \
        nut.target \
        nut-driver-enumerator.path \
        "

FILES:${PN} += " \
            ${systemd_system_unitdir}/nut-driver@.service \
            ${datadir} \
            /var/state/ups \
            "

REQUESTED_DISTRO_FEATURES = "systemd"
