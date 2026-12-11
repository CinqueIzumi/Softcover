#!/bin/bash
# Usage: measure.sh <outdir> — after push.sh, walks Reading, Explore, Library (All, flung to the end and back),
# the biggest list ("Shelf 0"), Profile and the Reading Atlas on emulator-5560. Per screen it records the peak
# Java heap while scrolling, the reachable heap of a dump taken after a GC, whether the app survived, and for
# the Atlas the seconds until its stats show. A screen that kills the app is recorded and the app restarted.
OUT=$1; mkdir -p "$OUT"; : "${END_TITLE:?set by baseline.sh}"
H=$(cd "$(dirname "$0")" && pwd)
SDK="$HOME/Library/Android/sdk/platform-tools"
A="$SDK/adb -s ${SERIAL:-emulator-5560}"
P=nl.rhaydus.softcover
ACT=$P/.orchestration.presentation.MainActivity
NAV_Y=2200
RESULTS="$OUT/results.txt"

ui() { $A shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1; $A pull /data/local/tmp/ui.xml "$OUT/ui.xml" >/dev/null 2>&1; }
find_label() { ui; python3 -I "$H/ui.py" "$OUT/ui.xml" "$1"; }
tap_label() { local xy; xy=$(find_label "$1"); [ -n "$xy" ] && $A shell input tap $xy && return 0; echo "label not found: $1" >&2; return 1; }
alive() { $A shell pidof $P >/dev/null; }
heap_kb() { $A shell dumpsys meminfo $P | awk '/Java Heap:/{print $3}'; }
# Always starts offline: a start-up refresh online prunes the seeded books the server does not know.
launch() { $A shell cmd connectivity airplane-mode enable; $A shell am force-stop $P; $A shell am start -W -n $ACT >/dev/null; sleep 20; }
# Taps a bottom tab; backs out of any detail screen a stray touch opened, before and after.
on_detail() { ui; python3 -I "$H/ui.py" "$OUT/ui.xml" | grep -q "'Navigate back'"; }
tab() {
  local t
  for t in 1 2 3; do
    while on_detail; do $A shell input keyevent BACK; sleep 2; done
    $A shell input swipe 540 900 540 1500 60; sleep 2
    $A shell input tap $1 $NAV_Y; sleep 3
    on_detail || return 0
  done
}
flings() { $A shell "for i in \$(seq $1); do input swipe 540 $2 540 $3 60; done"; }

# Runs "$@" in the background and keeps the highest Java heap sampled until it ends.
PEAK=0
peak_while() {
  "$@" & local job=$! kb
  PEAK=0
  while kill -0 $job 2>/dev/null; do
    kb=$(heap_kb); [ -n "$kb" ] && [ "$kb" -gt "$PEAK" ] && PEAK=$kb
    sleep 1
  done
  wait $job
}

# Appends every OutOfMemoryError stack trace logged so far to oom.txt, caught or fatal.
save_oom() { $A logcat -d | grep -A 25 OutOfMemoryError > "$OUT/oom.txt"; }

# Records one screen: survival, peak heap, Java heap after a GC, reachable bytes of the dump.
snap() {
  local name=$1 extra=$2
  save_oom
  if ! alive; then
    echo "$name died=yes peakKB=$PEAK $extra oomLines=$($A logcat -d | grep -c OutOfMemoryError)" | tee -a "$RESULTS"
    launch; return
  fi
  $A exec-out screencap -p > "$OUT/$name.png"
  $A shell am dumpheap -g $P /data/local/tmp/$name.hprof
  sleep 10
  local java; java=$(heap_kb)
  $A pull /data/local/tmp/$name.hprof "$OUT/$name.raw.hprof" >/dev/null && $A shell rm /data/local/tmp/$name.hprof
  "$SDK/hprof-conv" "$OUT/$name.raw.hprof" "$OUT/$name.hprof" && rm "$OUT/$name.raw.hprof"
  python3 -I "$H/hprof_hist.py" "$OUT/$name.hprof" 60 > "$OUT/$name.hist.txt"
  local reach; reach=$(awk '/reachable objects/{print $(NF-1)}' "$OUT/$name.hist.txt")
  echo "$name died=no peakKB=$PEAK javaAfterGcKB=$java reachableMB=$reach $extra" | tee -a "$RESULTS"
}

: > "$RESULTS"
$A logcat -c
launch

peak_while flings 8 1700 500; snap reading


# Library: the All shelf, flung until the screen stops changing with END_TITLE (the shelf's last book, set by
# baseline.sh) on it; the dump is taken there, the worst case. A frozen UI also stops changing, so the title is
# what proves the end. Each batch appends the top visible label to progress.txt.
tab 477; sleep 8
tap_label "Switch shelf" && sleep 2 && tap_label "All" && sleep 8
to_end() {
  local last="" now="" n=0
  while [ $n -lt 1000 ] && alive; do
    flings 50 1900 300; n=$((n + 1))
    ui; now=$(python3 -I "$H/ui.py" "$OUT/ui.xml" | grep -v offline | md5)
    echo "$(date +%H:%M:%S) library $((n * 50)) flings: $(python3 -I "$H/ui.py" "$OUT/ui.xml" | grep '#' | head -1 | cut -c14-)" >> "$OUT/progress.txt"
    [ "$now" = "$last" ] && python3 -I "$H/ui.py" "$OUT/ui.xml" "$END_TITLE" | grep -q . && break; last=$now
  done
  if [ $n -lt 1000 ] && alive; then echo $((n * 50)); else echo "never reached $END_TITLE"; fi > "$OUT/library-flings.txt"
}
peak_while to_end; snap library "flingsToEnd=$(cat "$OUT/library-flings.txt" 2>/dev/null)"

# The biggest list, from the shelf switcher.
if alive; then
  tap_label "Switch shelf" && sleep 2
  for i in 1 2 3 4 5 6; do [ -n "$(find_label "Shelf 0")" ] && break; $A shell input swipe 540 2000 540 1200 300; sleep 1; done
  tap_label "Shelf 0" && sleep 8
fi
peak_while flings 40 1900 300; snap list

tab 731; sleep 4
tap_label "Your profile"; sleep 15
peak_while flings 8 1700 500; snap profile

# Reading Atlas: seconds from the tap until "From N finished books" replaces the placeholder.
for i in 1 2 3; do [ -n "$(find_label "Reading Atlas")" ] && break; $A shell input swipe 540 1800 540 900 300; sleep 1; done
START=$(date +%s); tap_label "Reading Atlas"; READY=timeout
while [ $(( $(date +%s) - START )) -lt 180 ] && alive; do
  [ -n "$(find_label "finished books")" ] && READY=$(( $(date +%s) - START )) && break
done
peak_while flings 12 1700 500; snap atlas "statsReadySec=$READY"

# Explore needs the network; run it last, online, then check the seeded library survived any sync.
alive || launch
$A shell cmd connectivity airplane-mode disable; sleep 10
tab 604; sleep 25
peak_while flings 12 1700 500; snap explore
$A shell cmd connectivity airplane-mode enable; sleep 3
$A shell am force-stop $P
$A exec-out run-as $P cat databases/books.db > "$OUT/after.db"
$A exec-out run-as $P cat databases/books.db-wal > "$OUT/after.db-wal" 2>/dev/null
echo "user_books after run: $(sqlite3 "$OUT/after.db" "SELECT COUNT(*) FROM user_books")" | tee -a "$RESULTS"
rm -f "$OUT/after.db" "$OUT/after.db-wal" "$OUT/after.db-shm"
save_oom
echo "OOM lines in logcat: $($A logcat -d | grep -c OutOfMemoryError)" | tee -a "$RESULTS"
