SUMMARY = "Geophone out-of-tree kernel drivers (ADS1256, ADS1262/ADS1263) and their overlays"
DESCRIPTION = "IIO drivers for the seismic ADCs of the Geophone stations, from the \
geophone-dev/kernel-modules repository: ads1256 (TI ADS1255/ADS1256, Waveshare AD/DA) and \
ti-ads1262 (mainline ADS1262/ADS1263 driver backported to the Raspberry Pi kernels, Waveshare \
AD HAT). Also builds the device tree overlays ads1256-waveshare and ads1263-waveshare."
HOMEPAGE = "https://github.com/geophone-dev/kernel-modules"
SECTION = "kernel"
LICENSE = "GPL-2.0-only & GPL-2.0-or-later"
LIC_FILES_CHKSUM = "file://LICENSE;md5=b234ee4d69f5fce4486a80fdaf4a4263"

SRC_URI = "git://github.com/geophone-dev/kernel-modules.git;protocol=https;branch=main"
SRCREV = "8197bcd155ec66baa3ac76703dbf61d5748cbda1"
PV = "0.2+git"

inherit module deploy

# The ti-ads1262 overlay is run through cpp (vendored dt-bindings headers) and dtc.
DEPENDS += "dtc-native"

# module.bbclass splits the modules into kernel-module-ads1256 and kernel-module-ti-ads1262;
# ${PN} itself pulls in both.
RPROVIDES:${PN} += "kernel-module-ads1256 kernel-module-ti-ads1262"
MAKE_TARGETS = "modules dtbo"

GEOPHONE_OVERLAYS = "ads1256/ads1256-waveshare.dtbo ti-ads1262/ads1263-waveshare.dtbo"

# The overlays go to the deploy directory, not into the root file system: on a Raspberry Pi
# the firmware reads them from the boot partition. To use one, add it to the boot files and
# to config.txt, for example in a kas file:
#   IMAGE_BOOT_FILES:append = " geophone-overlays/ads1263-waveshare.dtbo;overlays/ads1263-waveshare.dtbo"
#   RPI_EXTRA_CONFIG:append = "\ndtoverlay=ads1263-waveshare\n"
#   do_image_wic[depends] += "geophone-kernel-modules:do_deploy"
do_deploy() {
    install -d ${DEPLOYDIR}/geophone-overlays
    for o in ${GEOPHONE_OVERLAYS}; do
        install -m 0644 ${B}/$o ${DEPLOYDIR}/geophone-overlays/
    done
}
addtask deploy after do_compile before do_build
