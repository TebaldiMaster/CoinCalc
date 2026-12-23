#!/bin/sh
set -eu
cd "$(dirname "$0")"
export COINCALC_REVIEW=1
exec /usr/bin/python3 platforms/linux/main.py "$@"
