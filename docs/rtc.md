# Real-time clock (RTC)

The Raspberry Pi has no clock that runs while it is off. Without an RTC the
system clock starts at the image date (systemd's build-time epoch) and jumps
when chrony gets its first time from GNSS or NTP, often 30 to 60 s after boot.
A battery-backed RTC on I2C gives the right time, within a second or so, from
early boot on, also without GNSS fix or network.

## Hardware

Default chip: **DS3231** (temperature-compensated crystal, ±2 ppm, about 0.2 s
a day). Any module with its own coin cell works, e.g. the common "DS3231 for
Raspberry Pi" boards.

| RTC module | Raspberry Pi header |
|------------|---------------------|
| VCC        | pin 1, 3.3 V (not 5 V: the module's I2C pull-ups go to VCC) |
| SDA        | pin 3, GPIO2 (SDA1) |
| SCL        | pin 5, GPIO3 (SCL1) |
| GND        | pin 6 or 9 |

I2C1 is free on the bench: the ADS1263 HAT uses SPI0 and GPIO17/18/22, the
GNSS receiver is on USB, PPS on GPIO8. A DS3231 shows up at address 0x68
(`i2cdetect -y 1` shows `UU` there once the driver has it); other chips use
other addresses.

A PiJuice HAT (its tools are in the image) has its own RTC at 0x68. With a
PiJuice do not add a second module; set `GEOPHONE_RTC = "ds1339"` to use its
clock.

Some DS3231 boards charge the coin cell through a diode and resistor. With a
non-rechargeable CR2032 remove that diode or resistor (see the board's notes).

## Image settings

`kas/pas-node.yml`, option `GEOPHONE_RTC`:

| Value       | Meaning |
|-------------|---------|
| `ds3231`    | default (Pi 3, Pi 4, Zero 2 W) |
| other chip  | `ds1307`, `ds1339`, `ds1340`, `mcp7940x`, `mcp7941x`, `pcf8523`, `pcf8563`, `pcf85063`, `pcf85063a`, `pcf2127`, `pcf2129`, `pcf2131`, `rv3028`, `rv3032`, `rv8803`, `abx80x` (the `i2c-rtc` overlay parameter; the list with the kernel modules is in `pas-node-conf.bb`) |
| `rpi`       | Pi 5 / CM5 only: their onboard RTC (default there; coin cell on the Pi 5's J5 connector or in the CM5 base board's holder) |
| `none`      | no RTC |

`GEOPHONE_RTC_BUS` says where an `i2c-rtc` chip is: `i2c1` (default, pins 3/5)
or `i2c_csi_dsi` (i2c-10 on a CM4). `kas/raspberrypi-cm4.yml` sets `pcf85063a` on
`i2c_csi_dsi` (another chip there goes back to `i2c1` unless the bus is set too), the RTC of the Waveshare CM4 Mini Base Board and of the official
CM4 IO Board. With an external chip on a Pi 5 / CM5 the image switches the
onboard RTC off (`dtparam=rtc=off`), so that the chip is `rtc0`. Per board:
[boards.md](boards.md).

Change it like the other options, in a kas file of your own:

    local_conf_header:
      my-rtc: |
        GEOPHONE_RTC = "pcf8523"

An unknown value stops the build with the list of valid ones.

## What the image does

1. `config.txt` gets `dtoverlay=i2c-rtc,<chip>` (the overlay is in the stock
   overlay set of meta-raspberrypi), with `,i2c_csi_dsi` for that bus. It
   enables the bus and declares the chip. With `rpi` nothing is added.
2. `systemd-modules-load` loads the I2C controller driver (`i2c-bcm2835` on
   I2C1 of a Pi 3/4/CM4, plus `i2c-mux-pinctrl` for `i2c_csi_dsi`;
   `i2c-designware-platform` on a Pi 5/CM5) and the chip's driver
   (`/etc/modules-load.d/geophone-rtc.conf`) before `sysinit.target`. The Pi 5
   driver (`rtc-rpi`) is built into the kernel.
3. When the driver registers `rtc0`, the kernel sets the system clock from it
   (`CONFIG_RTC_HCTOSYS`, `recipes-kernel/linux/files/rtc.cfg`). That is before
   chronyd, gpsd and geod start.
4. chrony keeps the RTC right: `rtcsync` in the stock `chrony.conf` puts the
   kernel in 11-minute mode, which writes the system time to `rtc0` every
   11 minutes while chrony reports the clock synchronised. A first-time RTC is
   thus set at the latest 11 minutes after the first GNSS/NTP sync.
5. chrony does not treat the RTC as a time source. Until GNSS or NTP answers,
   `chronyc tracking` says `Leap status : Not synchronised`, so geod's time
   quality stays "not synchronised" on RTC time alone. When the source comes,
   the correction is small; `makestep 1 3` still steps if the RTC is off by
   more than 1 s (for example after months without power), otherwise chrony
   slews.

Without the module on the bus the driver's probe fails with one line in
`dmesg`, no `rtc0` appears and the Pi boots as without an RTC. A DS3231 or
PCF8523 whose oscillator stopped (empty or new cell) reports an invalid time;
the kernel then leaves the clock alone instead of setting it to 2000-01-01.

## Checking on the Pi

    dmesg | grep -i rtc           # "registered as rtc0", "setting system clock to ..."
    cat /sys/class/rtc/rtc0/name  # e.g. rtc-ds1307 1-0068
    hwclock -r                    # time in the RTC
    timedatectl                   # "RTC time", "System clock synchronized"
    chronyc tracking

Set the RTC at once, without waiting the 11 minutes, when chrony is synced:

    chronyc waitsync 10 && hwclock --systohc

## An SD card that is already flashed

The kernel option and the module list are in the rootfs and come with the next
RAUC bundle. The overlay line is in `config.txt` on the boot partition, which a
bundle does not change (docs/ota.md). So, once per card, on the Pi (the boot
partition is mounted on `/boot`):

    rtc=ds3231        # the GEOPHONE_RTC value of the image
    mountpoint -q /boot && ls /boot/overlays/i2c-rtc.dtbo && \
      { grep -q '^dtoverlay=i2c-rtc' /boot/config.txt || \
        echo "dtoverlay=i2c-rtc,$rtc" >> /boot/config.txt; } && sync

then install the bundle built with this change and reboot
(`scripts/ota-deploy.sh root@<pi>`). A card flashed from a new image has the
line already.
