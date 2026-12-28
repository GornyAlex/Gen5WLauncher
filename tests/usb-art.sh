#!/bin/sh
# Pass the output directory from simulation/run.sh. Run the real collector against mock paths.
set -eu
b=$(cd "$1" && pwd)
usb=$(mktemp -d "$b/usb test.XXXXXX")
mkdir "$usb/bin"
cp usb-sonata-logs/NEMESIS.data "$usb"
sed -e 's|^export PATH=.*|export PATH="$MOCK/bin:/bin:/usr/bin"|' \
    -e 's|^    trace=/data/data/com.gen5w.launcher/files|    trace="$MOCK/files"|' \
    -e 's|/data/nemesis|"$MOCK/none"|g;s|/data/local/tmp/nemesis|"$MOCK/none"|g;s|/data/anr|"$MOCK/none"|g;s|/data/tombstones|"$MOCK/none"|g;s|/data/system|"$MOCK/none"|g' \
    -e 's|/proc/|"$MOCK/proc/"|g' usb-sonata-logs/NEMESIS.sh > "$usb/NEMESIS.sh"
for program in getprop logcat dumpsys sync ps; do
    echo '#!/bin/sh' > "$usb/bin/$program"
    echo 'exit 0' >> "$usb/bin/$program"
    chmod +x "$usb/bin/$program"
done
export MOCK="$usb"
mkdir "$usb/proc"
touch "$usb/proc/uptime" "$usb/proc/meminfo" "$usb/proc/loadavg"
for name in example samples; do
    cp -R "$b/$name" "$usb/files"
    src="$usb/files/aa-art-b512"
    echo '1798495498377 200413 start_b512' > "$usb/files/home-events.log"
    echo private > "$src/art24.png"
    echo private > "$src/sample.tmp"
    if [ "$name" = example ]; then
        ln -s "$src/art24.png" "$src/art22.png"
        dest="$usb/Sonata-Logs-1"
    else
        dest="$usb/Sonata-Logs-2"
    fi
    echo '1798495498477 200513 bt_prev' >> "$usb/files/home-events.log"
    echo '1798495498478 200514 bt_native_ok' >> "$usb/files/home-events.log"
    echo '1798495498479 200515 bt_private' >> "$usb/files/home-events.log"
    sh "$usb/NEMESIS.sh"
    grep -q 'END OF SNAPSHOT' "$dest/report.txt"
    grep -q 'start_b512' "$dest/launcher.txt"
    grep -q 'bt_prev' "$dest/launcher.txt"
    grep -q 'bt_native_ok' "$dest/launcher.txt"
    if grep -q 'bt_private' "$dest/launcher.txt"; then exit 1; fi
    cmp "$src/index.csv" "$dest/aa-art/index.csv"
    for f in "$src"/art[01][0-9].png "$src"/art2[0-3].png; do
        [ -f "$f" ] && [ ! -L "$f" ] || continue
        cmp "$f" "$dest/aa-art/${f##*/}"
    done
    [ ! -e "$dest/aa-art/sample.tmp" ] && [ ! -e "$dest/aa-art/art24.png" ] || exit 1
    if [ "$name" = example ]; then [ ! -e "$dest/aa-art/art22.png" ]; fi
    mv "$usb/files" "$usb/$name"
done
sh "$usb/NEMESIS.sh"
grep -q 'No readable B5.12' "$usb/Sonata-Logs-3/report.txt"
echo 'USB 1.6: two independent exports, bounds, symlink exclusion, older version without artwork OK'
