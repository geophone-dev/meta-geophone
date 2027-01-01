DESCRIPTION = "The miniSEED library provides a framework for manipulation of SEED data records"
SECTION = "devel"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM ?= "file://${COMMON_LICENSE_DIR}/Apache-2.0;md5=89aea4e17d99a7cacdbeed46a0096b10"

SRC_URI = "git://github.com/EarthScope/libmseed.git;protocol=https;branch=main;tag=v${PV} \
           file://0001-Add-support-for-cmake.patch  \
        "

SRCREV = "a6e464d87f7ce3e42272d43520e36473d093dee4"

inherit cmake