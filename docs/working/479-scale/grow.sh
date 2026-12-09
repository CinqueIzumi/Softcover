#!/bin/bash
# Usage: grow.sh <books> <source books.db> <out.db> — copies the source and grows it with grow.sql.
set -e
cp "$2" "$3"
{ echo "CREATE TEMP TABLE cfg(n INTEGER); INSERT INTO cfg VALUES ($1);"; cat "$(dirname "$0")/grow.sql"; } | sqlite3 "$3"
sqlite3 "$3" "VACUUM;"
for t in user_books user_book_reads book_tag_cross_ref progress_history reading_journals list_books book_series authors; do
  printf '%s=%s ' $t "$(sqlite3 "$3" "SELECT COUNT(*) FROM $t")"
done; echo; ls -la "$3" | awk '{print "bytes " $5}'
