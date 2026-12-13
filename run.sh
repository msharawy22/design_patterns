#!/bin/sh
cd "$(dirname "$0")"
[ -f ParcelHub.jar ] || ./build.sh
java -jar ParcelHub.jar
