#!/bin/bash
# Usage: watch_client.sh <log> <command...>
# Runs the command and writes its output to the log. A game that is still running after half an hour waits for
# something that will never happen, such as the button of a message box. What it waits for is added to the log.
log="$1"; shift
set -o pipefail
(
  sleep "${LIMIT:-1800}"
  echo "The game did not finish in time" >> "$log"
  for pid in $(pgrep -f "^[^ ]*java .*(immersiverailroading.scenario=|KnotClient)"); do
    timeout 30 jstack "$pid" >> "$log" 2>&1
    kill -9 "$pid"
  done
) > /dev/null 2>&1 &
watch=$!
: > "$log"
"$@" 2>&1 | tee -a "$log"
result=$?
pkill -P "$watch" 2> /dev/null; kill "$watch" 2> /dev/null
exit "$result"
