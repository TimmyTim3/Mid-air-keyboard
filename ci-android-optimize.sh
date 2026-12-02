#!/usr/bin/env bash
set -euo pipefail
python3 - <<'PY'
from pathlib import Path
p = Path("app/build.gradle.kts")
s = p.read_text()
old = 'versionCode = 2; versionName = "1.1.0" }'
new = 'versionCode = 2; versionName = "1.1.0"; ndk { abiFilters += setOf("arm64-v8a") } }'
if old in s:
    s = s.replace(old, new, 1)
elif 'abiFilters' not in s:
    raise SystemExit("Could not find Android defaultConfig line to apply ABI filter")
p.write_text(s)
PY
