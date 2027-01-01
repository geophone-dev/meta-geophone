# meta-raspberrypi installs /etc/fw_env.config. raspberrypi3 and
# raspberrypi0-wifi use our own copy (files/<machine>/fw_env.config).
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"
