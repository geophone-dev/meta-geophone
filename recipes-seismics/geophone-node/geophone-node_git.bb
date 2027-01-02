SUMMARY = "Geophone node service (geod): ADC, miniSEED 3 storage and Geophone Link"
DESCRIPTION = "Node software for the passive three-component station prototype on a \
Raspberry Pi: reads the ADC (simulator, Waveshare ADS1263 HAT over spidev or the ti-ads1262 IIO driver), writes miniSEED 3 files \
and talks Geophone Link to a station. Replaces the old ADS1256/ZeroMQ geod."
HOMEPAGE = "https://github.com/geophone-dev/geophone-node"
SECTION = "seismics"
# The repository is private and has no licence file yet.
LICENSE = "CLOSED"

# Private repository: fetched over SSH with the build user's GitHub key.
SRC_URI = "git://git@github.com/geophone-dev/geophone-node.git;protocol=ssh;branch=main"
SRCREV = "b8b1a13ebda841fcc2a86da905a05232ece58d25"
PV = "0.1.0+git"

DEPENDS = "openssl miniseed"

inherit cmake

EXTRA_OECMAKE += "-DGEONODE_TESTS=OFF -DGEONODE_SYSTEM_LIBMSEED=ON"

# Keep the full source pin with geod, including in an offline A/B root filesystem.
# This works with older pins whose geod --version reports only the project version.
do_install:append() {
    install -d "${D}${datadir}/${BPN}"
    printf 'geophone-node %s\n' '${SRCREV}' > "${D}${datadir}/${BPN}/source.manifest"
}

FILES:${PN} += "${datadir}/${BPN}/source.manifest"

# Both install ${bindir}/geod.
RCONFLICTS:${PN} = "geod"
RREPLACES:${PN} = "geod"
