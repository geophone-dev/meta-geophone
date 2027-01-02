# Geophone system.conf and the CA certificate that bundles must be signed with.
#
# The certificate comes from GEOPHONE_RAUC_KEYDIR (kas/base.yml), created once
# per build machine with scripts/rauc-keys.sh. It is not in this repository.
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"
FILESEXTRAPATHS:prepend := "${GEOPHONE_RAUC_KEYDIR}:"

RAUC_KEYRING_FILE = "ca.cert.pem"

# system.conf carries the board name (compatible): MACHINE, unless the board file sets
# GEOPHONE_BOARD (kas/raspberrypi-cm4.yml, which shares MACHINE with the Pi 4).
GEOPHONE_BOARD ??= "${MACHINE}"
PACKAGE_ARCH = "${MACHINE_ARCH}"

python geophone_check_keyring() {
    import os
    keydir = d.getVar('GEOPHONE_RAUC_KEYDIR')
    ca = os.path.join(keydir, 'ca.cert.pem')
    if not os.path.isfile(ca):
        bb.fatal("RAUC CA certificate %s not found. Create the keys once with "
                 "'scripts/rauc-keys.sh %s' (see docs/ota.md)." % (ca, keydir))
}
do_fetch[prefuncs] += "geophone_check_keyring"

do_install:prepend() {
    sed -i "s/@@MACHINE@@/${GEOPHONE_BOARD}/g" ${UNPACKDIR}/system.conf
}
