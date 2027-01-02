# meta-geophone

Yocto layer for the Geophone Raspberry Pi station: `geod`, `adc-read`,
RAUC A/B updates (OTA), GNSS time, and a PREEMPT_RT kernel.

Branch `wrynose` targets **Yocto Project 6.0 "Wrynose"** (LTS, supported until
April 2030). Older branches (`dunfell`, `kirkstone`, `main` for
mickledore/nanbield) are kept for reference and are no longer maintained.

## Supported boards

| Board                          | kas file                     | MACHINE                  |
|--------------------------------|------------------------------|--------------------------|
| Raspberry Pi 4 (bench)         | `kas/raspberrypi4-64.yml`    | raspberrypi4-64          |
| Raspberry Pi 5                 | `kas/raspberrypi5.yml`       | raspberrypi5             |
| Raspberry Pi 3 B/B+            | `kas/raspberrypi3-64.yml`    | raspberrypi3-64          |
| Raspberry Pi 3 B/B+, 32-bit    | `kas/raspberrypi3.yml` (no PREEMPT_RT) | raspberrypi3   |
| Raspberry Pi Zero 2 W          | `kas/raspberrypi0-2w-64.yml` | raspberrypi0-2w-64       |
| Compute Module 4 (Waveshare CM4 Mini Base Board) | `kas/raspberrypi-cm4.yml` | raspberrypi4-64 |
| Compute Module 5 (Waveshare CM5 Mini Base Board) | `kas/raspberrypi-cm5.yml` | raspberrypi-cm5-io-board |

Add `:kas/pas-node.yml` for the PAS node hardware (ADS1263, GNSS, PPS, RTC).
What differs between the boards (UART, RTC, USB, flashing a CM's eMMC):
[docs/boards.md](docs/boards.md).

## Build with kas (recommended)

    pip install kas
    git clone -b wrynose https://github.com/geophone-dev/meta-geophone
    cd meta-geophone
    kas build kas/raspberrypi4-64.yml

The image is written to `build/tmp/deploy/images/<machine>/`.
Layer revisions are pinned in `kas/base.lock.yml`; refresh them with
`kas lock kas/base.yml`.

SDK:

    kas shell kas/raspberrypi4-64.yml -c "bitbake geophone-image -c populate_sdk"

## Build with repo

The `wrynose` branch of
[geophone-manifests](https://github.com/geophone-dev/geophone-manifests)
checks out the same revisions into `layers/`:

    repo init -u https://github.com/geophone-dev/geophone-manifests -b wrynose
    repo sync
    TEMPLATECONF=$PWD/layers/meta-geophone/conf/templates/geophone \
        source layers/openembedded-core/oe-init-build-env build
    bitbake geophone-image

## Layer dependencies (branch `wrynose`)

* bitbake 2.18, openembedded-core, meta-yocto (meta-poky)
* meta-openembedded: meta-oe, meta-multimedia, meta-networking, meta-perl, meta-python, meta-webserver
* meta-rauc
* meta-raspberrypi

Since Yocto 6.0 there is no combined `poky` repository: bitbake, OE-Core and
meta-yocto are separate repositories.

## Options

* `GEOPHONE_KERNEL_RT = "0"` builds the stock kernel instead of PREEMPT_RT.
* `GEOPHONE_ROOTFS_SLOT_SIZE` sets the size of each A/B rootfs slot (default 2048M).

## OTA updates (RAUC)

The image uses an A/B layout with a data partition and boots through U-Boot
with boot counting. Create the signing keys once with `scripts/rauc-keys.sh`,
build `geophone-bundle` and install it with `scripts/ota-deploy.sh`.
Details, limits and the first flash: [docs/ota.md](docs/ota.md).

    scripts/rauc-keys.sh
    kas build kas/raspberrypi4-64.yml:kas/pas-node.yml --target geophone-bundle
    scripts/ota-deploy.sh root@<pi-address>
