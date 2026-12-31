#!/bin/bash
# Shows the first errors of a log at the top of the run on GitHub, so that nobody has to search the whole log.
grep -E -A3 "error: |What went wrong|SCENARIO.*failed|Exception in thread|Caused by: |failed!|Mixin apply.*failed" "$1" \
  | grep -v "^--" | cut -c1-300 | head -40 \
  | awk '{ text = text (NR > 1 ? "%0A" : "") $0 } END { if (NR) print "::error title=Errors::" text }'
