#!/bin/sh
# Shows the errors of a log on the run's page, where they can be read without an account. Always fails.
grep -E "error:|failed|\*\* " "$1" | sort -u | head -40 | sed "s|$PWD/||g" | awk '{ gsub(/%/, "%25"); printf "%s%%0A", $0 } END { print "" }' | sed 's/^/::error::/'
tail -30 "$1"
exit 1
