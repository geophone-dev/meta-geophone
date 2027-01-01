#!/bin/sh
# Install a RAUC bundle on a Geophone device over SSH and check that the new
# slot boots and is marked good (docs/ota.md). Run on the build machine.
#
#   scripts/ota-deploy.sh HOST [BUNDLE]
#
#   HOST     ssh destination, e.g. root@geophone.local (ssh options via SSH_OPTS)
#   BUNDLE   default: the newest geophone-bundle-*.raucb in
#            build/tmp/deploy/images/*/
#
# Exit status: 0 the device runs the new slot and it is marked good;
#              1 install failed; 2 the device fell back to the old slot or
#              did not come back within BOOT_TIMEOUT seconds.
set -eu

HOST=${1:?usage: $0 HOST [BUNDLE]}
BUNDLE=${2:-}
# A fallback takes three failed boots (3 x ~4 min) plus the old slot's boot.
BOOT_TIMEOUT=${BOOT_TIMEOUT:-1200}
SSH_OPTS=${SSH_OPTS:-}

if [ -z "$BUNDLE" ]; then
    # shellcheck disable=SC2012
    BUNDLE=$(ls -t build/tmp/deploy/images/*/geophone-bundle-*.raucb 2>/dev/null | head -n1 || true)
fi
if [ -z "$BUNDLE" ] || [ ! -f "$BUNDLE" ]; then
    echo "no bundle found; build it with: kas build <board>.yml --target geophone-bundle" >&2
    exit 1
fi

# shellcheck disable=SC2086
rsh() { ssh $SSH_OPTS -o BatchMode=yes -o ConnectTimeout=10 "$HOST" "$@"; }

booted_slot() { rsh "sed -n 's/.*rauc\.slot=\([^ ]*\).*/\1/p' /proc/cmdline"; }

echo "== bundle: $BUNDLE"
before=$(booted_slot)
echo "== $HOST runs slot $before"

remote=/data/rauc/update.raucb
# shellcheck disable=SC2086
scp $SSH_OPTS -o BatchMode=yes "$BUNDLE" "$HOST:$remote"
if ! rsh "rauc install $remote"; then
    rsh "rm -f $remote" || true
    echo "== rauc install failed" >&2
    exit 1
fi
rsh "rm -f $remote"

boot_id=$(rsh cat /proc/sys/kernel/random/boot_id)
echo "== rebooting"
rsh "systemctl reboot" || true

deadline=$(( $(date +%s) + BOOT_TIMEOUT ))
while :; do
    # Wait for a new boot (boot_id changed) in which rauc-mark-good has run;
    # geophone-health.service passes (or reboots on failure) before it.
    now=$(rsh "cat /proc/sys/kernel/random/boot_id; systemctl show -p ActiveState --value rauc-mark-good.service" 2>/dev/null || true)
    new_id=$(echo "$now" | sed -n 1p)
    state=$(echo "$now" | sed -n 2p)
    if [ -n "$new_id" ] && [ "$new_id" != "$boot_id" ] && [ "$state" = "active" ]; then
        break
    fi
    if [ "$(date +%s)" -ge "$deadline" ]; then
        echo "== $HOST did not finish booting within ${BOOT_TIMEOUT}s" >&2
        exit 2
    fi
    sleep 10
done

after=$(booted_slot)
rsh "rauc status" || true
if [ "$after" = "$before" ]; then
    echo "== FALLBACK: $HOST still runs slot $after; see 'journalctl -b -1 -u geophone-health' there" >&2
    exit 2
fi
echo "== OK: $HOST runs slot $after, marked good"
