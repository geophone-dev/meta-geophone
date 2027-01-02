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
SRCREV = "473997e58cfce34cc154f31b92c007526d65f909"
PV = "0.1.0+git"

DEPENDS = "openssl miniseed"

inherit cmake

EXTRA_OECMAKE += "-DGEONODE_TESTS=OFF -DGEONODE_SYSTEM_LIBMSEED=ON"

# Both install ${bindir}/geod.
RCONFLICTS:${PN} = "geod"
RREPLACES:${PN} = "geod"

# geod runs "timeout 3 chronyc -c -n tracking" for its time quality (--time chrony, the
# default with a hardware ADC).
RDEPENDS:${PN} += "chronyc coreutils"
