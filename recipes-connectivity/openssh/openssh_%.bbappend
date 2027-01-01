FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

# Host keys on the data partition, so they survive RAUC updates and do not
# change when the other slot boots (docs/ota.md). The recipe's
# sshd_hostkey_setup writes the HostKey lines into sshd_config;
# sshdgenkeys.service creates the keys there on first boot.
OPENSSH_HOST_KEY_DIR = "/data/ssh"
PACKAGECONFIG:append = " hostkey-ed25519"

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
