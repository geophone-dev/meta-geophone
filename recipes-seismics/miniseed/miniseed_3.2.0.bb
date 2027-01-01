SUMMARY = "libmseed: the miniSEED library"
DESCRIPTION = "The miniSEED library provides a framework for manipulation of SEED data records, \
miniSEED 2 and 3."
HOMEPAGE = "https://github.com/EarthScope/libmseed"
SECTION = "devel"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=86d3f3a95c324c9479bd8986968f4327"

SRC_URI = "git://github.com/EarthScope/libmseed.git;protocol=https;branch=main;tag=v${PV}"
SRCREV = "607d3ee26474dfdd48c8d7ef5ff926ef9b018cd1"

inherit cmake

# Upstream CMake since 3.1; installs the libmseed CMake package (mseed::mseed).
EXTRA_OECMAKE += "-DBUILD_STATIC_LIBS=OFF -DLIBMSEED_URL=OFF"

PROVIDES += "libmseed"
