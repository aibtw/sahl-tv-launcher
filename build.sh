#!/usr/bin/env bash
set -euo pipefail
launcher_root="$(cd "$(dirname "$0")" && pwd)"
exec python3 "$launcher_root/tools/build.py" "$@"
