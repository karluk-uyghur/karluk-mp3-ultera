#!/usr/bin/env bash
set -euo pipefail

export JAVA_TOOL_OPTIONS="-Duser.home=/home/appuser -Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7"

gradle :app:testDebugUnitTest \
  --tests "com.example.ExampleUnitTest" \
  --tests "com.example.KarlukDomainUnitTest" \
  --tests "com.example.KarlukV2QualityAndSecurityTest.local_logger*" \
  --tests "com.example.KarlukV2QualityAndSecurityTest.clean_wipe*" \
  --tests "com.example.KarlukV2QualityAndSecurityTest.manual_update*" \
  --tests "com.example.KarlukV2QualityAndSecurityTest.localization*" \
  --tests "com.example.KarlukV2QualityAndSecurityTest.performance*" \
  --tests "com.example.KarlukV2QualityAndSecurityTest.reliability*"
