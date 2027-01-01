include pijuice.inc 

S = "${UNPACKDIR}/${BB_GIT_DEFAULT_DESTSUFFIX}/Firmware"

SRC_URI:append = " \
        file://0001-Add-cmake-script-to-build-firmware-update-utility.patch \
"

inherit cmake