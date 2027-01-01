SUMMARY = "Geophone node service (geod): ADC, miniSEED 3 storage and Geophone Link"
DESCRIPTION = "Node software for the passive three-component station prototype on a \
Raspberry Pi: reads the ADC (simulator, Waveshare ADS1263 HAT), writes miniSEED 3 files \
and talks Geophone Link to a station. Replaces the old ADS1256/ZeroMQ geod."
HOMEPAGE = "https://github.com/geophone-dev/geophone-node"
SECTION = "seismics"
# The repository is private and has no licence file yet.
LICENSE = "CLOSED"

# Private repository: fetched over SSH with the build user's GitHub key.
SRC_URI = "git://git@github.com/geophone-dev/geophone-node.git;protocol=ssh;branch=main"
SRCREV = "1808628cd7429136416b4a86d695ba9ffb4896fa"
PV = "0.1.0+git"

DEPENDS = "openssl miniseed"

inherit cmake

EXTRA_OECMAKE += "-DGEONODE_TESTS=OFF -DGEONODE_SYSTEM_LIBMSEED=ON"

# Both install ${bindir}/geod.
RCONFLICTS:${PN} = "geod"
RREPLACES:${PN} = "geod"
