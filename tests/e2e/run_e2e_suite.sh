#!/usr/bin/env bash
set -euo pipefail

export JAVA_TOOL_OPTIONS="-Duser.home=/home/appuser -Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7"

gradle :app:testDebugUnitTest \
  --tests "com.example.MainActivityLaunchRobolectricTest" \
  --tests "com.example.KarlukV2QualityAndSecurityTest"
