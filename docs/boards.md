# Boards

The image and the PAS node configuration (`kas/pas-node.yml`) build for these
Raspberry Pi boards. The Pi 4 is the bench board; the others were added on
2027-01-02 and have so far only been checked with `bitbake -p` / `bitbake -g`
(CI), not on hardware.

    kas build kas/<board>.yml                    # base image
    kas build kas/<board>.yml:kas/pas-node.yml   # PAS node (ADS1263, GNSS, PPS, RTC)

| Board | kas file | MACHINE | Kernel config | PREEMPT_RT |
|-------|----------|---------|---------------|------------|
| Pi 4 B | `raspberrypi4-64.yml` | raspberrypi4-64 | bcm2711_defconfig | yes |
| Pi 3 B/B+ | `raspberrypi3-64.yml` | raspberrypi3-64 | bcm2711_defconfig | yes |
| Pi 3 B/B+, 32-bit | `raspberrypi3.yml` | raspberrypi3 | bcm2709_defconfig | no (no RT on 32-bit ARM) |
| Zero 2 W | `raspberrypi0-2w-64.yml` | raspberrypi0-2w-64 | bcm2711_defconfig | yes |
| CM4 on Waveshare CM4 Mini Base Board | `raspberrypi-cm4.yml` | raspberrypi4-64 | bcm2711_defconfig | yes |
| Pi 5 | `raspberrypi5.yml` | raspberrypi5 | bcm2712_defconfig | yes |
| CM5 on Waveshare CM5 Mini Base Board | `raspberrypi-cm5.yml` | raspberrypi-cm5-io-board | bcm2712_defconfig | yes |

The 40-pin header has the same pins on all of them, so the ADS1263 HAT (SPI0,
CS GPIO22, DRDY GPIO17, RESET GPIO18), the PPS wire (GPIO8) and a DS3231 on I2C1
are wired as on the Pi 4 (docs/rtc.md, geophone-node docs/ads1263-hat.md).

## What differs

| | Pi 3 / Zero 2 W | Pi 4 | CM4 | Pi 5 | CM5 |
|--|--|--|--|--|--|
| Serial console | GPIO14/15 (PL011, Bluetooth off) | GPIO14/15 (mini UART) | GPIO14/15 | debug connector (ttyAMA10) | kernel and login on GPIO14/15 (ttyAMA0); firmware and U-Boot on the debug UART |
| GNSS on UART (`GEOPHONE_GNSS = "uart"`) | `disable-bt`, console on tty1 | `disable-bt`, console on tty1 | `disable-bt`, console on tty1 | `dtparam=uart0=on`, console stays | console on tty1 |
| RTC default (`GEOPHONE_RTC`) | `ds3231` on I2C1 | `ds3231` on I2C1 | `pcf85063a` on the base board (i2c-10) | `rpi` (onboard) | `rpi` (onboard) |
| I2C1 driver | i2c-bcm2835 | i2c-bcm2835 | i2c-bcm2835 | i2c-designware-platform (RP1) | i2c-designware-platform (RP1) |
| USB | 4 ports (Pi 3), 1 micro-USB OTG (Zero 2 W) | 4 ports | needs `dtoverlay=dwc2,dr_mode=host` (set) | 4 ports | 2 ports (USB 3) |
| Storage | SD | SD | eMMC, or SD on a CM4 Lite | SD | eMMC, or SD on a CM5 Lite |

With `GEOPHONE_GNSS = "uart"` gpsd reads the UART on GPIO14/15: `/dev/serial0`,
on a Pi 5 / CM5 `/dev/ttyAMA0`. Check after the first boot that no console is on
it: `cat /sys/class/tty/console/active` must not list that device.

## Notes per board

**Raspberry Pi 3.** Use `raspberrypi3-64.yml`: same kernel configuration as
the Pi 4 and PREEMPT_RT. The 32-bit `raspberrypi3.yml` stays for old cards.
1 GB RAM is enough for the node.

**Raspberry Pi Zero 2 W.** 512 MB RAM, Wi-Fi only (no Ethernet), one micro-USB
OTG port: a USB GNSS receiver needs an OTG adapter or a powered hub; the GNSS
module on the UART is the simpler choice here. Check memory use of geod and the
RAUC install (`free -m`, `journalctl -k | grep -i oom`) on the first runs.

**Raspberry Pi 5.** Power it with 5 V / 5 A (the official supply) when USB
devices are attached. The onboard RTC needs a battery on connector J5 to keep
time while unplugged (the official rechargeable ML-2020 cell; the image does
not switch on charging, `dtparam=rtc_bbat_vchg`, and a CR2032 must never be
charged). With an external RTC (`GEOPHONE_RTC =
"ds3231"`) the image adds `dtparam=rtc=off`. GPIO and SPI go through the RP1
chip; the ADS1263 overlay and the PPS overlay use the same `brcm,pins` nodes
that the stock `spi0-1cs` overlay uses on a Pi 5, but DRDY latency and PPS
jitter have to be measured again on this board.

**CM4 on the Waveshare CM4 Mini Base Board (A or B).**
- USB 2.0 of the CM4 is off by default; `kas/raspberrypi-cm4.yml` sets
  `ENABLE_DWC2_HOST = "1"` (`dtoverlay=dwc2,dr_mode=host`), otherwise the USB-A
  ports and a USB GNSS receiver do not work.
- RTC: PCF85063A at 0x51 on i2c-10 (`dtoverlay=i2c-rtc,pcf85063a,i2c_csi_dsi`,
  as in Waveshare's wiki for base board B; not confirmed for A). That bus is
  shared with the camera/display connectors, which then cannot be used. Put a
  CR1220 in the holder. Check on the first boot with `i2cdetect -y 10` (`UU` at
  0x51) and `hwclock -r`. Without that chip the driver only logs a probe
  failure; use `GEOPHONE_RTC = "ds3231"` (I2C1) or `"none"` then.
- Base board A: Waveshare's wiki says the fan header's PWM pin is GPIO18, which
  is the ADS1263 RESET line. Do not plug a fan into it while the ADC HAT is
  used. Base board B drives its fan through an I2C controller (EMC2301), so
  GPIO18 stays free.
- The CM4 build has MACHINE raspberrypi4-64, so its files in
  `build/tmp/deploy/images/raspberrypi4-64/` have the same names as the Pi 4
  ones. Build it in its own directory so the wrong card cannot be written:
  `KAS_BUILD_DIR=build-cm4 kas build kas/raspberrypi-cm4.yml:kas/pas-node.yml`.
- eMMC: set the BOOT jumper/switch, connect the USB-C port to the build machine and
  run `rpiboot` (github.com/raspberrypi/usbboot); the eMMC shows up as a disk.
  Write the image with `bmaptool copy geophone-image-raspberrypi4-64.rootfs.wic.bz2
  /dev/sdX`, remove the jumper and power-cycle. A CM4 Lite boots from the SD slot.
- RAUC bundles carry `compatible=geophone-raspberrypi-cm4`, so a Pi 4 bundle is
  refused on a CM4 and the other way round.

**CM5 on the Waveshare CM5 Mini Base Board (A or B).**
- meta-raspberrypi's `raspberrypi-cm5-io-board` machine: Pi 5 kernel, the
  firmware picks the CM5 device tree (`bcm2712-rpi-cm5-cm5io.dtb`, CM5 Lite
  `cm5l`), the serial console is on GPIO14/15.
- RTC: the CM5's own; the base board's holder takes a CR1220 / ML1220.
- eMMC: hold the BOOT button while connecting the USB-C port, then
  `rpiboot -d mass-storage-gadget64` and write the image as for the CM4. A CM5
  Lite boots from the SD slot.
- Booting from an NVMe SSD (M.2 slot of base board B) is not supported: the
  A/B layout, RAUC and U-Boot expect the system on `mmcblk0`.

## Not yet done

- Nothing of the above has run on the boards yet; first full builds and boots
  are needed for each (kernel, U-Boot, RAUC slot switch, RTC, GNSS, ADS1263).
- PREEMPT_RT latency, DRDY latency and PPS jitter only measured (estimated) for
  the Pi 4.
