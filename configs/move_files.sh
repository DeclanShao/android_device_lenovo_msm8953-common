#!/sbin/sh
#
# Move the firmware variant that matches this SoC into /vendor/firmware.
#
# Runs once, from the updater, in the recovery the package is flashed from,
# with /vendor mounted. It is an install helper, so it lives in the
# package's install/ directory and in no image.
#
# A device whose firmware is signed per SoC keeps one set per baseband under
# /vendor/firmware/variant/<baseband>/, because a single zip has to serve
# every board it targets and the sets cannot be swapped. The Adreno zap
# shader is signed for the SoC it runs on: the wrong one is not merely
# unused, it fails to load, and only one of the two may end up in
# /vendor/firmware/. The TB-8703 family is split exactly that way, its
# APQ8053 boards taking variant/apq and its MSM8953 boards variant/msm, so
# neither set can be dropped at build time for any of them.
#
# A device with a single firmware set ships no variant/ directory, and this
# script then does nothing at all.

baseband="$(getprop ro.boot.baseband)"

if [ -z "$baseband" ]; then
    # Not every recovery has ro.boot.* imported, but the bootloader puts the
    # baseband on the command line either way.
    for arg in $(cat /proc/cmdline); do
        case "$arg" in
            androidboot.baseband=*) baseband="${arg#*=}" ;;
        esac
    done
fi

src="/vendor/firmware/variant/$baseband"

if [ -z "$baseband" ] || [ ! -d "$src" ]; then
    echo "move_files: keeping the firmware as shipped"
    exit 0
fi

mv "$src"/* /vendor/firmware/ || exit 1
rm -rf /vendor/firmware/variant
