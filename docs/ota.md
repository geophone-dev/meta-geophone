# OTA updates with RAUC

The Raspberry Pi image updates itself with [RAUC](https://rauc.io) A/B slots.
An update writes a new rootfs (with its kernel) into the slot that is not
running, switches U-Boot to it and reboots. If the new slot does not come up
healthy, U-Boot goes back to the old slot after three tries.

## SD card layout

`files/wic/geophone-ab-raspberrypi.wks.in`:

| Partition | Label      | Contents | Updated by RAUC |
|-----------|------------|----------|-----------------|
| p1 vfat   | `boot`     | firmware, `config.txt`, DTBs and overlays, U-Boot, `boot.scr`, `uboot.env` | no |
| p2 ext4   | `rootfs_A` | slot A: rootfs, kernel in `/boot` | yes |
| p3 ext4   | `rootfs_B` | slot B | yes |
| p4 ext4   | `data`     | `/data`: miniSEED, RAUC state, SSH host keys and keys | no, kept |

Slot size: `GEOPHONE_ROOTFS_SLOT_SIZE` (default 2048M). `/data` grows to the
end of the card on first boot (`geophone-grow-data.service`, `x-systemd.growfs`).
Use an SD card of 8 GB or more.

**Not updated by a bundle:** everything on the boot partition, so changes to
`config.txt`/`RPI_EXTRA_CONFIG`, device tree overlays, the GPU firmware, U-Boot
and `boot.scr` still need the SD card to be reflashed (or the files copied by
hand; docs/rtc.md shows this for the RTC
overlay line). Also lost on update: anything changed in `/etc` or `/home` on the
device. Keep such state in `/data`.

## Boot and rollback

* `boot.scr` (`dynamic-layers/raspberrypi/recipes-bsp/rpi-uboot-scr`) reads
  `BOOT_ORDER` and `BOOT_A_LEFT` / `BOOT_B_LEFT` from `uboot.env`, takes one try
  off the chosen slot, and boots its kernel with `root=/dev/mmcblk0pN rauc.slot=X`.
* After `rauc install`, RAUC puts the new slot first with 3 tries.
* `geophone-health.service` runs before `boot-complete.target`. It waits up to
  3 minutes for `/boot` and `/data` mounted, sshd active and a global IP
  address, and for `geod.service` if such a unit is installed and enabled
  (the image does not ship one yet). On success `rauc-mark-good.service`
  marks the slot good, its tries are reset, and the slot is recorded in
  `/data/rauc/last-good-slot`.
* The check can only fail right after an update, when that file names the
  other slot: then the Pi reboots, and after three failed boots U-Boot takes
  the old slot. A slot that passed before and a freshly flashed card are
  never failed, so a missing network cable does not cause a reboot loop.
* `/boot` and `/data` are mounted with `nofail`, so a failed mount does not
  stop in emergency mode but fails the health check.
* The hardware watchdog (systemd `RuntimeWatchdogSec=30s`) and `panic=10`
  reset a hung or panicking kernel, which also uses up a try.

## Keys (once per build machine)

Bundles are signed; the device accepts only bundles signed by a key issued by
the CA built into its image.

    scripts/rauc-keys.sh                  # creates build/rauc-keys/

Or keep them outside the checkout and point the build at them:

    scripts/rauc-keys.sh ~/geophone-keys/rauc
    export GEOPHONE_RAUC_KEYDIR=~/geophone-keys/rauc

Keep `ca.key.pem` safe and never commit any of these files. Without the keys
`geophone-image` and `geophone-bundle` stop with an error that names this script.

Optionally bake public keys for root login into the image:

    export GEOPHONE_SSH_AUTHORIZED_KEYS=~/.ssh/id_ed25519.pub

Keys can also be added on the device to `/data/ssh/authorized_keys`, which
survives updates (`~/.ssh` of root does not).

## First installation (once per SD card)

The A/B layout needs one manual flash:

    kas build kas/raspberrypi4-64.yml:kas/pas-node.yml
    sudo bmaptool copy build/tmp/deploy/images/raspberrypi4-64/geophone-image-raspberrypi4-64.rootfs.wic.bz2 /dev/sdX

## Updating a device

Build the bundle (it builds the image too):

    kas build kas/raspberrypi4-64.yml:kas/pas-node.yml --target geophone-bundle

Install it over SSH from the build machine:

    scripts/ota-deploy.sh root@<pi-address>

The script copies the bundle to `/data/rauc/`, runs `rauc install`, reboots and
waits (up to `BOOT_TIMEOUT`, default 20 min) for a new boot in which
`rauc-mark-good` has run. It exits 0 if the Pi runs the new slot,
and 2 if it fell back to the old one (then see
`journalctl -b -1 -u geophone-health` on the Pi).

By hand on the Pi:

    rauc status                 # slots, which is booted, which is good
    rauc install /data/rauc/geophone-bundle-raspberrypi4-64.raucb
    systemctl reboot

The bundle format is `verity` with `adaptive=block-hash-index`, so it can
later be installed straight from an HTTP server with range support
(`rauc install https://...`), fetching only changed blocks.
