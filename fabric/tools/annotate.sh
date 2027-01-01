#!/bin/bash
# Shows the first errors of a log at the top of the run on GitHub, so that nobody has to search the whole log.
show() {
  cut -c1-300 | awk -v title="$1" '{ text = text (NR > 1 ? "%0A" : "") $0 } END { if (NR) print "::error title=" title "::" text }'
}
grep -E -A3 "error: |What went wrong|SCENARIO.*failed|GAMETEST .*[1-9][0-9]* failed|GAMETEST [^0-9].* failed|Exception in thread|Caused by: |failed!|Mixin apply.*failed" "$1" \
  | grep -v "^--" | head -40 | show Errors
# What the game said last, as it may have been closed without any error
grep -E "^\[[0-9:]{8}\]" "$1" | tail -15 | show "End of the game log"
# Where a game that had to be closed was waiting, see watch_client.sh
grep -A18 -E '^"(Render thread|main|Scenario|Server thread)"' "$1" | head -60 | show "Waiting here"
