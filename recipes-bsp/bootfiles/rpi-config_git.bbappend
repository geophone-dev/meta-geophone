# meta-raspberrypi already writes enable_uart and the kernel/U-Boot entry.
do_deploy:append() {
    CONFIG=${DEPLOYDIR}/${BOOTFILES_DIR_NAME}/config.txt

    # Free the PL011 UART (ttyAMA0) from Bluetooth on Pi 3: needed for the GNSS receiver.
    if [ -n "${ENABLE_RPI3_SERIAL_CONSOLE}" ]; then
        echo "" >> $CONFIG
        echo "dtoverlay=disable-bt" >> $CONFIG
    fi

    if [ -n "${BAUDRATE_UART}" ]; then
        echo "" >> $CONFIG
        echo "init_uart_baud=${BAUDRATE_UART}" >> $CONFIG
    fi
}
