FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

# Optional: a file with public keys that may log in as root, built into the
# image as /etc/ssh/authorized_keys (kas/base.yml, docs/ota.md). Empty: none.
GEOPHONE_SSH_AUTHORIZED_KEYS ??= ""

python () {
    keys = d.getVar('GEOPHONE_SSH_AUTHORIZED_KEYS')
    if keys:
        import os
        if not os.path.isfile(keys):
            bb.fatal("GEOPHONE_SSH_AUTHORIZED_KEYS = %s: file not found" % keys)
        d.appendVarFlag('do_install', 'file-checksums', ' %s:True' % keys)
}

do_install:append() {
    if [ -n "${GEOPHONE_SSH_AUTHORIZED_KEYS}" ]; then
        install -m 0644 ${GEOPHONE_SSH_AUTHORIZED_KEYS} ${D}${sysconfdir}/ssh/authorized_keys
    fi
}

FILES:${PN}-sshd += "${sysconfdir}/ssh/authorized_keys"
