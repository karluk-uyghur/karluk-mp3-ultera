#!/usr/bin/env bash
set -euo pipefail

export JAVA_TOOL_OPTIONS="-Duser.home=/home/appuser -Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7"

gradle :app:testDebugUnitTest \
  --tests "com.example.ExampleRobolectricTest" \
  --tests "com.example.MainActivityLaunchRobolectricTest.more_than_999*" \
  --tests "com.example.MainActivityLaunchRobolectricTest.corrupted_datastore*" \
  --tests "com.example.MainActivityLaunchRobolectricTest.self_healing*" \
  --tests "com.example.MainActivityLaunchRobolectricTest.migration*" \
  --tests "com.example.MainActivityLaunchRobolectricTest.openTelegramChannel*" \
  --tests "com.example.MainActivityLaunchRobolectricTest.shareApp*" \
  --tests "com.example.MainActivityLaunchRobolectricTest.user_preferences*"
