include pijuice.inc 

DEPENDS = " \
        python3-smbus \
        python3-urwid \
        "

S = "${UNPACKDIR}/${BB_GIT_DEFAULT_DESTSUFFIX}/Software/Source"

SRC_URI:append = " \            
    file://0002-Fix-setuptools-issue.patch \
    "

inherit setuptools3

do_install:prepend() {
    export PIJUICE_BUILD_BASE=1
}

do_install:append() {
    # Prebuilt GUI launchers (32- and 64-bit ARM): the image is headless.
    rm -fv ${D}${bindir}/pijuice_gui32 ${D}${bindir}/pijuice_gui64

    rm -rv ${D}${datadir}
}

FILES:${PN} += " \
            ${bindir}/pijuice_gui.py \
            ${bindir}/pijuice_tray.py \
            "
