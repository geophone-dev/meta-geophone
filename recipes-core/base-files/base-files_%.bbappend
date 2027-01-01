FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"

# Mount point of the data partition (fstab), kept across RAUC updates.
dirs755 += "/data"
