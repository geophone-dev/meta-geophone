DESCRIPTION = "Daemon which distributes seismic signal over the network"
SECTION = "devel"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://license.md;md5=4859e97a9c7780e77972d989f0823f28"

DEPENDS += "adc-read cppzmq spdlog cli11 concurrentqueue"

PV = "0.0.1+git"
SRCREV = "fb1d9091b34fade7ade694c6ce995411008f1546"
SRC_URI = "git://github.com/geophone-dev/geod.git;protocol=https;branch=master"

inherit cmake pkgconfig systemd

EXTRA_OECMAKE += "-DSYSTEMD_UNIT_PATH=${systemd_system_unitdir}"

SYSTEMD_SERVICE:${PN} = "geod.service"
