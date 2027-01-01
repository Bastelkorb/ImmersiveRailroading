#!/usr/bin/env bash
# Prints the commit of the last push to a branch that a workflow was successful for. What changed since then has to be
# tested. The commit before the push is not enough: its run may have failed, or this push may have stopped it.
# Prints nothing if there is none, all versions are tested then.
# Usage: last_tested.sh <owner/repository> <workflow file> <branch>
set -euo pipefail
# Public data, so the workflow needs no further permission for its token
url="https://api.github.com/repos/$1/actions/workflows/$2/runs?branch=$3&event=push&status=success&per_page=1"
commit=$(curl -fsS --retry 3 --retry-delay 5 "$url" | jq -r '.workflow_runs[0].head_sha // empty') || commit=""
if [ -n "$commit" ] && git merge-base --is-ancestor "$commit" HEAD 2>/dev/null; then
  echo "$commit"
else
  echo "No successful run of $2 to compare with" >&2
fi
