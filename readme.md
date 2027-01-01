# meta-geophone

Yocto layer for the Geophone Raspberry Pi station: `geod`, `adc-read`,
SWUpdate A/B update, GNSS time, and a PREEMPT_RT kernel.

Branch `wrynose` targets **Yocto Project 6.0 "Wrynose"** (LTS, supported until
April 2030). Older branches (`dunfell`, `kirkstone`, `main` for
mickledore/nanbield) are kept for reference and are no longer maintained.

## Supported boards

| MACHINE           | kas file                 |
|-------------------|--------------------------|
| raspberrypi4-64   | `kas/raspberrypi4-64.yml` |
| raspberrypi5      | `kas/raspberrypi5.yml`    |
| raspberrypi3      | `kas/raspberrypi3.yml` (32-bit, serial console on ttyAMA0) |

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
* meta-swupdate
* meta-raspberrypi

Since Yocto 6.0 there is no combined `poky` repository: bitbake, OE-Core and
meta-yocto are separate repositories.

## Options

* `GEOPHONE_KERNEL_RT = "0"` builds the stock kernel instead of PREEMPT_RT.
* `geophone-update-image` (SWUpdate) has `sw-description` files only for
  raspberrypi3 and raspberrypi0-wifi.
* `files/wic/ts-raspberrypi.wks` is an A/B + data partition layout; use it with
  `WKS_FILE = "ts-raspberrypi.wks"`.
