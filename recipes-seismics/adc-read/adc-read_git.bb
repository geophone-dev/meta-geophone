DESCRIPTION = "Library and console utility which read data from ADS1256/ADS1263 and write it to stdout"
SECTION = "devel"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=3b83ef96387f14655fc854ddc3c6bd57"

DEPENDS += " \
    wiring-pi \
    bcm2835 \
    cli11 \
    concurrentqueue \
    asio \
    spdlog \
    date \
    "

PV = "0.0.1+git"
SRCREV = "26107643119deeacdf01a2816607685170b83437"
SRC_URI = "git://github.com/geophone-dev/adc-reader.git;protocol=https;branch=master \
           file://0001-Link-the-adcr-library-with-spdlog.patch \
          "

inherit cmake pkgconfig
