#!/bin/sh
cd "$(dirname "$0")"
[ -f ParcelHub.jar ] || ./build.sh
java -cp ParcelHub.jar com.parcelhub.app.ScenarioRunner
