#!/bin/sh
# Grow the root partition to the end of the disk, then grow its ext4
# filesystem online. Runs once (first boot); see plexus-growfs.service.
set -eu

# Root device from the kernel command line (root=/dev/mmcblk0p2, PARTUUID=..., UUID=...).
ROOT=$(sed -n 's/.*root=\([^ ]*\).*/\1/p' /proc/cmdline)
case "$ROOT" in
    PARTUUID=*) ROOT=$(readlink -f "/dev/disk/by-partuuid/${ROOT#PARTUUID=}") ;;
    UUID=*)     ROOT=$(readlink -f "/dev/disk/by-uuid/${ROOT#UUID=}") ;;
esac

PART=$(basename "$ROOT")
DISK=/dev/$(basename "$(readlink -f "/sys/class/block/$PART/..")")
NUM=$(cat "/sys/class/block/$PART/partition")

echo "plexus-growfs: growing $ROOT (partition $NUM of $DISK)"

# Keep the start, extend the size to the maximum. The disk is in use, so
# write the table without asking the kernel to re-read all of it...
echo ", +" | sfdisk --force --no-reread --no-tell-kernel -N "$NUM" "$DISK"
# ...then tell the kernel about just this partition's new size.
partx --update --nr "$NUM" "$DISK"
# ext4 grows online while mounted.
resize2fs "$ROOT"

mkdir -p /var/lib/plexus-growfs
touch /var/lib/plexus-growfs/done
echo "plexus-growfs: done"
