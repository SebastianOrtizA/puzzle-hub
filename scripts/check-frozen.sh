#!/usr/bin/env bash
# Verifies every file listed in any frozen.txt still has its recorded sha256. Usage: scripts/check-frozen.sh [--update <frozen.txt> <dir>]
set -euo pipefail
if [ "${1:-}" = "--update" ]; then
  list=$2; dir=$3; base=$(dirname "$list")
  (cd "$base" && find "$dir" -type f | sort | xargs sha256sum | sed "s/ \*/  /") >> "$list"
  exit 0
fi
fail=0
while IFS= read -r list; do
  base=$(dirname "$list")
  while read -r sum path; do
    case "$sum" in ''|\#*) continue ;; esac
    if ! echo "$sum  $base/$path" | sha256sum -c --quiet - 2>/dev/null; then echo "FROZEN FILE CHANGED: $base/$path"; fail=1; fi
  done < "$list"
done < <(find . -name frozen.txt -not -path '*/build/*')
exit $fail
