SUMMARY = "Geophone RAUC update bundle"
DESCRIPTION = "Signed RAUC bundle with the geophone-image rootfs for the A/B \
slots. Install on the device with 'rauc install' or scripts/ota-deploy.sh \
(docs/ota.md)."
LICENSE = "MIT"

inherit bundle

# Must match system.conf of rauc-conf (recipes-core/rauc/rauc-conf.bbappend).
GEOPHONE_BOARD ??= "${MACHINE}"
RAUC_BUNDLE_COMPATIBLE = "geophone-${GEOPHONE_BOARD}"
RAUC_BUNDLE_VERSION = "${GEOPHONE_VERSION}"
RAUC_BUNDLE_DESCRIPTION = "Geophone ${GEOPHONE_BOARD}"
GEOPHONE_VERSION ??= "0.1.0"

# verity: the bundle is checked block by block while it is installed, and
# can be streamed over HTTP later.
RAUC_BUNDLE_FORMAT = "verity"

RAUC_BUNDLE_SLOTS = "rootfs"
RAUC_SLOT_rootfs = "geophone-image"
RAUC_SLOT_rootfs[fstype] = "ext4"
# Lets RAUC skip blocks that are already on the target (HTTP streaming).
RAUC_SLOT_rootfs[adaptive] = "block-hash-index"

# Signing key and certificate from scripts/rauc-keys.sh (not in this repository).
RAUC_KEY_FILE = "${GEOPHONE_RAUC_KEYDIR}/geophone-dev.key.pem"
RAUC_CERT_FILE = "${GEOPHONE_RAUC_KEYDIR}/geophone-dev.cert.pem"
RAUC_KEYRING_FILE = "${GEOPHONE_RAUC_KEYDIR}/ca.cert.pem"
