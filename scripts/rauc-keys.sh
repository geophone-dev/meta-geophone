#!/bin/sh
# Create the RAUC CA and bundle signing key for Geophone images (docs/ota.md).
#
#   scripts/rauc-keys.sh [KEYDIR]      default KEYDIR: build/rauc-keys
#
# Writes into KEYDIR:
#   ca.cert.pem             CA certificate; built into the image (keyring)
#   ca.key.pem              CA private key; keep it offline, needed only to
#                           issue a new signing key
#   geophone-dev.key.pem    signing key for bundles (geophone-bundle)
#   geophone-dev.cert.pem   signing certificate, issued by the CA
#
# Devices accept only bundles signed by a key issued by their CA. Losing the
# CA key means new devices can still be flashed, but devices in the field
# can only be updated with bundles signed by a key the old CA issued.
# Never commit these files.
set -eu

KEYDIR=${1:-build/rauc-keys}
DAYS=${DAYS:-7300}

if [ -e "$KEYDIR/ca.cert.pem" ]; then
    echo "$KEYDIR/ca.cert.pem already exists, not overwriting" >&2
    exit 1
fi

mkdir -p "$KEYDIR"
umask 077
cd "$KEYDIR"

cat > openssl.cnf <<'CNF'
[ req ]
distinguished_name = dn
prompt = no
[ dn ]
O = Geophone
[ v3_ca ]
basicConstraints = critical, CA:TRUE
keyUsage = critical, keyCertSign, cRLSign
subjectKeyIdentifier = hash
[ v3_leaf ]
basicConstraints = critical, CA:FALSE
keyUsage = critical, digitalSignature
subjectKeyIdentifier = hash
authorityKeyIdentifier = keyid:always
CNF

openssl req -x509 -new -nodes -newkey rsa:4096 -sha256 -days "$DAYS" \
    -config openssl.cnf -extensions v3_ca \
    -subj "/O=Geophone/CN=Geophone RAUC CA" \
    -keyout ca.key.pem -out ca.cert.pem

openssl req -new -nodes -newkey rsa:4096 -sha256 \
    -config openssl.cnf \
    -subj "/O=Geophone/CN=Geophone RAUC development signing" \
    -keyout geophone-dev.key.pem -out geophone-dev.csr.pem
openssl x509 -req -sha256 -days "$DAYS" \
    -in geophone-dev.csr.pem -CA ca.cert.pem -CAkey ca.key.pem -CAcreateserial \
    -extfile openssl.cnf -extensions v3_leaf \
    -out geophone-dev.cert.pem
rm -f geophone-dev.csr.pem

chmod 0644 ca.cert.pem geophone-dev.cert.pem
openssl verify -CAfile ca.cert.pem geophone-dev.cert.pem
echo "RAUC keys created in $(pwd)"
