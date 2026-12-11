#!/bin/bash
# Usage: push.sh <db file> — replaces the app's books.db on emulator-5560 (debug build, run-as) and turns networking off.
set -e
A="$HOME/Library/Android/sdk/platform-tools/adb -s ${SERIAL:-emulator-5560}"
P=nl.rhaydus.softcover
$A shell cmd connectivity airplane-mode enable
$A shell am force-stop $P
$A push "$1" /data/local/tmp/books.db >/dev/null
$A shell chmod 644 /data/local/tmp/books.db
$A shell run-as $P rm -f databases/books.db-wal databases/books.db-shm databases/books.db.lck
$A shell run-as $P cp /data/local/tmp/books.db databases/books.db
$A shell rm /data/local/tmp/books.db
$A shell run-as $P ls -la databases/books.db
