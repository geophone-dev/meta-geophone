DESCRIPTION = "Geophone update image"

LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

# sw-description and emmcsetup.lua exist only for these boards
COMPATIBLE_MACHINE = "^(raspberrypi3|raspberrypi0-wifi)$"

inherit swupdate

SRC_URI = "\
    file://emmcsetup.lua \
    file://sw-description \
"

# images to build before building swupdate image
IMAGE_DEPENDS = "geophone-image"

# images and files that will be included in the .swu image
SWUPDATE_IMAGES = "geophone-image"

SWUPDATE_IMAGES_FSTYPES[geophone-image] = ".ext4.gz"
