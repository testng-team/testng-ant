#!/usr/bin/env bash
# Checks that run.sh fails when the run of a version fails, or is killed. Build the jar first.
set -eu
cd "$(dirname "$0")"
stub=$(mktemp)
trap 'rm -f "$stub"' EXIT
chmod +x "$stub"

expect_failure() { # name, and the command that replaces Maven for the jars of TestNG
  printf '#!/usr/bin/env bash\ncase "$*" in *artifactId=testng*) %s;; esac\n' "$2" > "$stub"
  local output status=0
  output=$(MVN=$stub ./run.sh 7.13.0 2>&1) || status=$?
  if [ "$status" -eq 0 ] || [[ $output != *"0 of 1 versions passed."* ]]; then
    printf '%s: run.sh gave the status %s\n%s\n' "$1" "$status" "$output" >&2
    exit 1
  fi
  echo "OK     $1"
}

expect_failure 'a run that fails' 'exit 1'
expect_failure 'a run that is killed' 'kill -9 $PPID'
