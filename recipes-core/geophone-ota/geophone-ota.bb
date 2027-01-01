SUMMARY = "Geophone RAUC A/B update support on the device"
DESCRIPTION = "Grows the data partition, keeps SSH host keys on it, enables the \
hardware watchdog and runs the health check that lets rauc-mark-good mark a new \
slot good. See docs/ota.md."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = " \
    file://geophone-grow-data.service \
    file://geophone-health.service \
    file://geophone-health-check \
    file://geophone-ota.tmpfiles \
    file://sshdgenkeys-data.conf \
    file://watchdog.conf \
"

S = "${UNPACKDIR}"

inherit systemd

SYSTEMD_SERVICE:${PN} = "geophone-grow-data.service geophone-health.service"

do_install() {
    install -d ${D}${systemd_system_unitdir} ${D}${libexecdir}
    install -m 0644 ${UNPACKDIR}/geophone-grow-data.service ${D}${systemd_system_unitdir}/
    sed -e 's!@LIBEXECDIR@!${libexecdir}!g' ${UNPACKDIR}/geophone-health.service \
        > ${D}${systemd_system_unitdir}/geophone-health.service
    install -m 0755 ${UNPACKDIR}/geophone-health-check ${D}${libexecdir}/

    install -d ${D}${nonarch_libdir}/tmpfiles.d
    install -m 0644 ${UNPACKDIR}/geophone-ota.tmpfiles ${D}${nonarch_libdir}/tmpfiles.d/geophone-ota.conf

    install -d ${D}${systemd_system_unitdir}/sshdgenkeys.service.d
    install -m 0644 ${UNPACKDIR}/sshdgenkeys-data.conf ${D}${systemd_system_unitdir}/sshdgenkeys.service.d/data.conf

    install -d ${D}${nonarch_libdir}/systemd/system.conf.d
    install -m 0644 ${UNPACKDIR}/watchdog.conf ${D}${nonarch_libdir}/systemd/system.conf.d/60-geophone-watchdog.conf
}

FILES:${PN} += " \
    ${systemd_system_unitdir} \
    ${nonarch_libdir}/tmpfiles.d \
    ${nonarch_libdir}/systemd/system.conf.d \
"

RDEPENDS:${PN} = "rauc rauc-mark-good libubootenv-bin parted iproute2 util-linux-mountpoint e2fsprogs-resize2fs"
