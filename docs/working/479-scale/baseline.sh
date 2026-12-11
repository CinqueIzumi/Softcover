#!/bin/bash
# Usage: baseline.sh <scratch dir> <label:apk>... — for each build, installs it and measures books2k.db and books40k.db.
S=$1; shift
H=$(cd "$(dirname "$0")" && pwd)
A="$HOME/Library/Android/sdk/platform-tools/adb -s ${SERIAL:-emulator-5560}"
for pair in "$@"; do
  label=${pair%%:*}; apk=${pair#*:}
  $A install -r "$apk" >/dev/null
  for size in 2k 40k; do
    rm -rf "$S/$label-$size"
    "$H/push.sh" "$S/books$size.db" >/dev/null
    # The All shelf's last book: statuses 1-5 plus the lists shown as Library tabs, as LibraryShelfQuery orders them.
    END_TITLE=$(sqlite3 "$S/books$size.db" "SELECT b.title FROM books b LEFT JOIN user_books ub ON ub.bookId = b.id
      WHERE ub.statusCode IN (1,2,3,4,5) OR b.id IN (SELECT bookId FROM list_books lb JOIN book_lists bl ON bl.id = lb.listId
      WHERE bl.name IN ('Owned', 'Shelf 0')) ORDER BY ub.dateAdded ASC, b.id ASC LIMIT 1")
    export END_TITLE
    echo "== $label $size"; "$H/measure.sh" "$S/$label-$size" 2>&1 | grep -vE "pulled|pushed|^File:|Waiting"
  done
done
