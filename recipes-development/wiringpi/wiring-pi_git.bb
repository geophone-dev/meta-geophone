DESCRIPTION = "Unofficial WiringPi Mirror"
SECTION = "devel"
LICENSE = "LGPL-3.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/LGPL-3.0-only;md5=bfccfe952269fff2b407dd11f2f3083b"

DEPENDS += "libxcrypt"

SRCREV = "e9821abdb4b4fe46a2ea9243471d339435fa7bde"
SRC_URI = "git://github.com/WiringPi/WiringPi.git;protocol=https;branch=master \
          file://0001-Add-cmake-script-to-build-the-wiring-pi-library.patch \
          file://0002-gpio-install-via-cmake.patch \
          "


inherit cmake pkgconfig
