SUMMARY = "TI ADS1256 Analog to digital converter SPI kernel driver module"
DESCRIPTION = "${SUMMARY}"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=b234ee4d69f5fce4486a80fdaf4a4263"

inherit module

PV = "0.1+git"
SRCREV = "5d89d7c657e0d10a84a0a7822ced2d6adc3d38cf"
SRC_URI = "git://github.com/geophone-dev/kernel-module-ads1256.git;protocol=https;branch=main \
           file://0001-Build-with-Linux-6.4-and-later.patch \
          "

# The inherit of module.bbclass will automatically name module packages with
# "kernel-module-" prefix as required by the oe-core build environment.
RPROVIDES:${PN} += "kernel-module-ads1256"
