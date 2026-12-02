#!/usr/bin/env bash
set -euo pipefail
python3 - <<'PY'
from pathlib import Path
root = Path("build.gradle.kts")
s = root.read_text()
s = "\n".join(line for line in s.splitlines() if "org.jetbrains.kotlin.plugin.compose" not in line) + "\n"
root.write_text(s)

p = Path("app/build.gradle.kts")
s = p.read_text()
s = "\n".join(line for line in s.splitlines() if
    "org.jetbrains.kotlin.plugin.compose" not in line
    and "buildFeatures { compose = true }" not in line
    and "compose-bom" not in line
    and "implementation(composeBom)" not in line
    and "activity-compose" not in line
    and "androidx.compose." not in line
    and "lifecycle-runtime-compose" not in line
    and "kotlinx-coroutines-android" not in line
) + "\n"
old = 'versionCode = 2; versionName = "1.1.0" }'
new = 'versionCode = 2; versionName = "1.1.0"; ndk { abiFilters += setOf("arm64-v8a") } }'
if old in s:
    s = s.replace(old, new, 1)
elif 'abiFilters' not in s:
    raise SystemExit("Could not find Android defaultConfig line to apply ABI filter")
p.write_text(s)

# The original preview-only Compose prototype is superseded by the native
# activity declared in the new manifest. Remove it so Compose is not packaged.
old_activity = Path("app/src/main/java/com/midairkeyboard/MainActivity.kt")
if old_activity.exists():
    old_activity.unlink()
PY
