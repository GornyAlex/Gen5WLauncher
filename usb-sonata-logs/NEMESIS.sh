#!/system/bin/sh
# One-shot, read-only vehicle diagnostics. Filtered diagnostics are written to USB.
export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
export LD_LIBRARY_PATH=/vendor/lib:/system/lib
umask 077
D=${0%/*}
[ "$D" = "$0" ] && D=.
[ -f "$D/NEMESIS.data" ] && [ -f "$D/NEMESIS.sh" ] || exit 1
[ ! -e "$D/NEMESIS.emergency" ] || exit 1
i=1
while [ "$i" -le 99 ]; do
    OUT="$D/Sonata-Logs-$i"
    if mkdir "$OUT" 2>/dev/null; then break; fi
    [ -d "$OUT" ] || exit 1
    i=$((i+1))
done
[ "$i" -le 99 ] || exit 1
R="$OUT/report.txt"
echo 'Gen5W media and buttons snapshot 1.7' > "$R" || exit 1
# No head, tail, sed, awk, printf, or busybox required.
section() {
    echo
    echo "[$1]"
}
# Only non-sensitive diagnostic lines. Heuristic filters cannot guarantee anonymity.
privacy='name: |device_name|display_name|latitude|longitude|location[ =:]|gps[ =:]|imei|imsi|ssid|password|authorization|bearer |token[ :=]|cookie|address[ :=]|contact[ :=]|dialing|incoming.?call|phone.?number|caller.?id|device.?name|bluetooth.?name|track.?title|album[ :=]|artist[ :=]|metadata[ :=]|@[a-z0-9_.-]+[.][a-z]+|([0-9a-f]{2}:){5}[0-9a-f]{2}|[0-9]{10,}|(^|[^a-z0-9])[a-hj-npr-z0-9]{17}([^a-z0-9]|$)'
relevant='currentfocus|focusedapp|focus(ed)? window|window focus|wm_(focus|pause|resume)|activity (pause|stop|idle) timeout|com[.]mnsoft[.]navi|widgetupdate|MODE_CHANGED|BTA_MUSIC_SERVICE|Avrcp|AudioFocus|MicomVolumePanel|AndroidRuntime|SecurityException|getTasks|Permission Denial|ivi_mode_broadcast|am_proc_start|am_on_(pause|resume)|HKMC_RadioNA|AudioPath|mode.?manager|modebase|micom(audio|key)|getstreamvolume|setstreamvolume|adjuststreamvolume|HomeSwitcher|Gen5WLauncher|com[.]gen5w[.]launcher|G5RadioArt|AAProjection|Android[ ._-]?Auto|phone.?projection|carplay|projection[.]|hard.?key|steering.?wheel|wheel.?key|key.?event|key.?dispatch|key.?code|key.?input|mode.?key|key.?mode|inputdispatcher|inputreader|audio(flinger|policy|service|track|focus|manager|source)|media(button|server|source|session)|setvolume|volume(change|key|control)|source(change|switch)|change(source|mode)|sirius|sxm|fmradio|radio(service|manager)|usb(host|device|handler)|watchdog| ANR |am_anr|am_crash|am_proc_died|am_kill|am_low_memory|not responding|timed[ -]?out|timeout|binder.*(fail|slow|block|starv)|deadobject|deadlock|fatal exception|lowmemorykiller|outofmemory|skipped [0-9]+ frames|slow dispatch|queue full|underrun'
filter() {
    grep -iE "$1" | grep -ivE "$privacy"
    rc=$?
    case "$rc" in 0) ;; 1) echo '(no matching lines)' ;; *) echo "Filter failed, code $rc" ;; esac
}
# Read a bounded number of headers. No message bodies or complete crash dumps.
headers() {
    j=0
    while [ "$j" -lt 24 ] && IFS= read -r line; do
        case "$line" in
            "Process: "*|"PID: "*|"Package: "*) echo "$line" ;;
        esac
        j=$((j+1))
    done
}
capture() {
    b=$1
    section "logcat $b"
    # Keep the boot event history. Limit the two noisy buffers on Gen5W.
    case "$b" in
        events) set -- ;;
        *) set -- -t 5000 'SXM65HD:S' 'JNI_Layer:S' 'ModeManager:S' ;;
    esac
    ( logcat -d -v time -b "$b" "$@"
      code=$?
      if [ "$code" != 0 ] && [ "$code" != 127 ] && [ "$#" -gt 0 ]; then
          echo "logcat $b retry without options" >&2
          logcat -d -v time -b "$b"
          code=$?
      fi
      echo "logcat $b exit=$code" >&2
    ) | grep -ivE 'CHANNEL_ART_vAccessCallback|CHANNEL_OBJECT_bIterator' | filter "$relevant"
    echo "finished $b"
}
{
    date
    echo "Uptime seconds: $(cat /proc/uptime)"
    echo "Android: $(getprop ro.build.version.release)"
    for cmd in logcat grep printf head tail gzip dumpsys; do
        if command -v "$cmd" >/dev/null 2>&1; then echo "$cmd available"; else echo "$cmd missing"; fi
    done
    section 'Current load and memory'
    cat /proc/loadavg
    if echo 'AAProjection timeout' | grep -iE "$relevant" | grep -ivE "$privacy" >/dev/null; then
        echo 'Filter self-test OK'
    else
        echo 'Filter self-test FAILED. No log contents exported.'
        exit 1
    fi
    grep -E '^(MemTotal|MemFree|MemAvailable|Buffers|Cached|SwapTotal|SwapFree|Dirty|Slab|Shmem):' /proc/meminfo
    # Read the three buffers concurrently, before any slow historical queries.
    for buf in main system events; do
        ( capture "$buf" ) > "$OUT/$buf.txt" 2>&1 &
    done
    # Also search the complete available buffers for OEM key and transport calls.
    # Keep only a narrow tag set. No pairing data or media metadata is requested.
    (
        for bufname in system main; do
            logcat -d -v time -b "$bufname" 'ModeKeyDispatcher:V' 'HkmcInputPolicyService:V' \
                'BluetoothAvrcpCT:V' 'BTA_BT_PLAYER_MANAGER:V' 'MobisAvrcpControllerService:V' \
                'AvrcpControllerService:V' 'AndroidRuntime:E' '*:S' 2>/dev/null |
                grep -ivE 'device[= :]|songName|address|metadata|title|artist|phone|contact|file:|content:|https?:|([[:xdigit:]]{2}:){3}' |
                filter 'KEYCODE_(SEEK|CHANNEL|MEDIA)|handleKeyForService|sendBTAudioCommand|MOBIS_(PLAY|PAUSE|NEXT|PREV)|sendPassThrough|BluetoothPlayerManager[.]java|onFallbackEvent.*keycode:(85|87|88|166|167|225|226)'
        done
    ) > "$OUT/bluetooth.txt" 2>&1 &
    # Read only the launcher's time / uptime / fixed event tokens.
    # Keep these separate from the phone-number filter in the logcat stream.
    trace=/data/data/com.gen5w.launcher/files
    (
        for file in "$trace/home-events.prev" "$trace/home-events.log"; do
            [ -f "$file" ] && [ ! -L "$file" ] || continue
            grep -E '^[0-9]{13} [0-9]{1,14} (start_b510|start_b511|start_b512|start_b513|aa_art_(missing|bytes|bitmap|uri|retry|failed|ready|bound|no_slot)|home_(create|resume|pause|intent|focus|blur|already_visible|pending|request|request_failed)|themes_(create|resume|pause|intent)|projection_home|bt_(oem_(bind|missing|denied|timeout|lost|connected|wait|api_missing|toggle|rejected|error)|seek_(missing|next|prev|error)|wheel_(up|down)|track_changed|wrong_mode|compat|request|play|pause|next|prev|playing|stopped|connected|disconnected|no_adapter|bind_failed|bind_timeout|denied|native_ok|rejected|uncertain|unavailable|key_sent|key_failed)|usb_attach|switcher_(online|offline)|(key_late|main_late|media|switcher)_ms_[0-9]+|(skip|mode|source|detach)_(unknown|off|none|fm|am|radio|sxm|bt_audio|nature_sound|android_auto|carplay|usb_music|disc|carlife|streaming|third_party))$' "$file"
        done
    ) > "$OUT/launcher.txt"
    if [ -s "$OUT/launcher.txt" ]; then
        echo 'Launcher history: launcher.txt (epoch ms, elapsed ms, event)'
    else
        echo 'No readable launcher history'
    fi
    # Only copy the fixed diagnostic slot names. Do not follow links or copy other app files.
    art="$trace/aa-art-b512"
    if [ -d "$art" ] && [ ! -L "$trace" ] && [ ! -L "$art" ] &&
       [ -s "$art/index.csv" ] && [ -f "$art/index.csv" ] && [ ! -L "$art/index.csv" ] &&
       mkdir "$OUT/aa-art"; then
        if cat "$art/index.csv" > "$OUT/aa-art/index.csv"; then
            count=0
            for path in "$art"/art[01][0-9].png "$art"/art2[0-3].png; do
                [ -f "$path" ] && [ ! -L "$path" ] && [ -s "$path" ] || continue
                name=${path##*/}
                if cat "$path" > "$OUT/aa-art/$name"; then
                    count=$((count+1))
                else
                    echo "Image copy failed: $name"
                fi
            done
            echo "Android Auto samples: $count PNG files, aa-art/index.csv"
        else
            echo 'Artwork index copy failed'
        fi
    else
        echo 'No readable Android Auto artwork index'
    fi
    # Inspect current input/focus before waiting for logcat on a busy unit.
    if command -v dumpsys >/dev/null 2>&1; then
        # Keep historical window state separate from the current window list.
        # Only emit short, fixed identifiers for the named components.
        section 'Last window ANR only'
        dumpsys window lastanr 2>/dev/null | while IFS= read -r line; do
            case "$line" in
                *"ANR time:"*|*"Waiting because no window has focus"*) echo "$line" ;;
                *"mFocusedApp="*|*"mCurrentFocus="*|*"Application at fault:"*|*"Window at fault:"*)
                    case "$line" in
                        *"mFocusedApp="*) label=focused_app ;;
                        *"mCurrentFocus="*) label=focused_window ;;
                        *) label=reported_target ;;
                    esac
                    case "$line" in
                        *com.gen5w.launcher*ThemeManagerActivity*) echo "$label=themes" ;;
                        *com.gen5w.launcher*MainActivity*) echo "$label=home" ;;
                        *com.google.android.projection.sink*) echo "$label=android_auto" ;;
                        *com.mnsoft.navi*) echo "$label=navigation" ;;
                        *com.nemesis.manager*) echo "$label=nemesis" ;;
                        *com.daudio.av.app.btaudio*) echo "$label=bluetooth" ;;
                        *"=null"*) echo "$label=none" ;;
                        *) echo "$label=other" ;;
                    esac ;;
            esac
        done
        for svc in input window audio cpuinfo; do
            section "$svc"
            ( dumpsys "$svc"; echo "dumpsys $svc exit=$?" ) 2>&1 | filter 'dumpsys .*exit=|timed out|timeout|unknown option|usage:|can.t find|error|unresponsive|input dispatch|dispatch(enabled|frozen|er|ing)|mCurrentFocus|mFocusedApp|mFocusedWindow|focused(application|window)|waiting because|input dispatching timed out|waitCause|waitStartTime|inputTargetWait|recentqueue|keyentry|pending key|last ANR|inboundqueue|pendingevent|waitqueue|outboundqueue|[a-z]+queue:|anr|focus stack|focus requester|audiomode|mMode|mStreamVolume|mute count|STREAM_MUSIC|ringer mode|volume controller|total:|load:|% (TOTAL|[0-9]+/)'
        done
    fi
    if command -v dumpsys >/dev/null 2>&1; then
        section 'Media broadcast actions in dump order (history may include repeated entries)'
        # Export only known actions, never the intent extras or receiver payloads.
        dumpsys activity broadcasts 2>/dev/null | grep -E 'com[.]hkmc[.].*(MODE_CHANGED|widgetupdate)' | while IFS= read -r line; do
            case "$line" in
                *com.hkmc.audio.btaudio.widgetupdate*) echo bt_audio.widgetupdate ;;
                *com.hkmc.sxmradio.widgetupdate*) echo sxmradio.widgetupdate ;;
                *com.hkmc.radio.widgetupdate*) echo radio.widgetupdate ;;
                *com.hkmc.gpmaudio.widgetupdate*) echo gpmaudio.widgetupdate ;;
                *com.hkmc.dipoaudio.widgetupdate*) echo dipoaudio.widgetupdate ;;
                *com.hkmc.nature_sound.widgetupdate*) echo nature_sound.widgetupdate ;;
                *com.hkmc.intent.action.MODE_CHANGED*) echo MODE_CHANGED ;;
                *com.hkmc.request.widgetupdate*) echo request.widgetupdate ;;
            esac
        done
        section 'Launcher version'
        dumpsys package com.gen5w.launcher 2>/dev/null | grep -E '^[ ]+version(Code|Name)=[0-9.]+([ ]|$)'
    fi
    date
    echo 'END OF LIVE STATE'
    sync
    section 'Processes'
    ps | filter '^(USER|UID)|gen5w|hkmc|hyundai|system_server|mediaserver|projection|sirius|androidauto|nemesis|surfaceflinger|app_process|com[.]android[.](radio|audio|media|bluetooth)'
    section 'Retained incidents and boots (file names only)'
    for f in /data/system/dropbox/*anr@* /data/system/dropbox/*crash@* /data/system/dropbox/*watchdog@* /data/system/dropbox/*lowmem@* /data/system/dropbox/SYSTEM_RESTART@* /data/tombstones/tombstone_*; do
        if [ -f "$f" ]; then echo "${f##*/}"; fi
    done
    # Limit the historical boot marker list.
    (
        set -- /data/system/dropbox/SYSTEM_BOOT@*
        while [ "$#" -gt 10 ]; do shift; done
        for f in "$@"; do
            if [ -f "$f" ]; then echo "${f##*/}"; fi
        done
    )
    echo 'incident index complete'

    section 'Retained ANR and watchdog process names'
    for f in /data/system/dropbox/*anr@*.txt* /data/system/dropbox/*watchdog@*.txt*; do
        [ -f "$f" ] && [ ! -L "$f" ] || continue
        echo "${f##*/}"
        case "$f" in
            *.txt) headers < "$f" ;;
            *.txt.gz) if command -v gzip >/dev/null 2>&1; then gzip -dc "$f" 2>/dev/null | headers; fi ;;
        esac | grep -E '^(Process: [a-zA-Z0-9_.:-]+|PID: [0-9]+|Package: [a-zA-Z0-9_.:-]+( v[0-9]+)?)$'
    done
    section 'Bluetooth player crash locations'
    for f in /data/system/dropbox/system_app_crash@*.txt; do
        [ -f "$f" ] && [ ! -L "$f" ] || continue
        grep -q '^Process: com[.]daudio[.]av[.]app[.]btaudio[.]ui' "$f" || continue
        echo "${f##*/}"
        grep -E '^[[:space:]]*at (com[.]daudio[.]av[.]app[.]btaudio[.]|com[.]broadcom[.]bt[.])[[:alnum:]_.$]+[(][[:alnum:]_.$]+[.]java:[0-9]+[)]$' "$f"
    done
    section 'ANR summaries'
    for f in /data/anr/traces.txt /data/anr/traces.txt.bak /data/anr/traces.txt.1; do
        [ -f "$f" ] && [ ! -L "$f" ] || continue
        echo "$f"
        filter '^----- pid |^Cmd line: |^"main"|^  at (android[.]os[.]Binder|android[.]media|com[.]gen5w|com[.]hkmc|com[.]android[.]server[.](audio|input|media))|^  - waiting to lock' < "$f"
    done
    section 'NEMESIS service logs'
    for base in /data/nemesis /data/local/tmp/nemesis; do
        for f in "$base"/nemesis.log.1 "$base"/nemesis.log "$base"/logs/*switcher*.log* "$base"/logs/*gen5w.launcher*.log* "$base"/logs/*projection*.log*; do
            [ -f "$f" ] && [ ! -L "$f" ] || continue
            case "$f" in *.log|*.log.1) ;; *) continue ;; esac
            echo "$f"
            filter 'HomeSwitcher|G5RadioArt|Gen5WLauncher|gen5w[.]launcher|projection[.]|watchdog|not responding|timed out|timeout|deadlock|fatal exception|killed|exited|restarted' < "$f"
        done
    done
    wait
    for buf in main system events; do
        if grep -q "^logcat $buf exit=0" "$OUT/$buf.txt"; then
            echo "logcat $buf exit=0 ($buf.txt)"
        else
            echo "Check $buf.txt for logcat errors"
        fi
    done
    echo 'END OF LIVE LOGS'
    sync
    echo 'END OF LOGS'
    date
    echo 'END OF SNAPSHOT'
} >> "$R" 2>&1
sync
grep -q '^END OF SNAPSHOT$' "$R" || exit 1
echo "Saved $R"
