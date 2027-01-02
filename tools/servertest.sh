#!/bin/bash
# Runs the built mod on real dedicated servers, as players install it:
#   tools/servertest.sh [neoforge] [fabric]
# For each loader: installs the server (NeoForge installer / Fabric launcher, cached in run/) and copies the mod jar.
# Pass 1: a throwaway world, "rtf exportpreset" writes the "Default" preset datapack (the same pack the in-game preset
# screen exports). Pass 2: a fresh world with that datapack in world/datapacks, "rtf selftest" (the mod's test command,
# enabled by -Drtf.selftest=true), then "rtf structures" (every overworld structure near the spawn, built and checked).
# Prints the result lines and every error / exception the log contains.
# PRESET=min|max|random:N exports a stress test preset instead of "Default" (tools/stressworld.sh).
# MODS="biomes-o-plenty ..." also installs these Modrinth projects with their dependencies (a folder: all its jars, tools/extramods.sh) and runs
# "rtf biomemods" in both worlds: the vanilla export world is the reference for the other mods' biomes.
# After the self test "rtf heights" writes the world's shape (run/heights-<loader>.txt); with both loaders the two must
# be identical. More (the FreeTerraForged release test plan): SEED=<number or text> another seed; PRESET=set:...seaLevel=
# ...;...lavaLevel=... with EXTREMES=1 checks such a world ("rtf extremes"); HEIGHTS_REF=<file> [HEIGHTS_MODE=heights|
# ground|all] the same shape as another run (MODS=biomes-o-plenty against a run without); LEGACY=<old version> a world
# of that release opened with this build has the same ground as a new one (no seams); NOPRESET=1 a vanilla reference
# world; SKIP_STRUCTURES=1 leaves the structure test out, SKIP_SELFTEST=1 the self test (quick runs that only need the
# world's shape: with both about 1 minute a loader instead of 6; compare such heights only with another SKIP_SELFTEST
# run: a few "base" samples come out 1-2 blocks off when the self test has generated the chunks around them). tools/uiparity.sh: the preset screen's world.
# FINGERPRINT=1 hashes every block and biome of chunks in several places first ("rtf fingerprint", run/fingerprint-<loader>.txt);
# FINGERPRINT_REF=<file> the generation must be the same as that run's (tools/comparefingerprint.py); the reference of
# this Minecraft version is tools/fingerprint/<mc>.txt (the same on both loaders; retake it, with the reason in the
# commit, when a change is meant to change the world). Fingerprints run
# with one world generation thread (-Dmax.bg.threads=1): vanilla's ores and kelp on chunk borders depend on the order
# the neighbours are decorated in, so with more threads two runs of the same build differ in a few full chunks.
# TILEBENCH=<tiles> the generator's median time per tile (cells and filters only, "rtf tilebench").
# SWAMPS=1 where the swamp biomes are against the river valleys and the heights (run/swamps-<loader>.txt, #28).
# PREVIEWMAPS="<name> <spec>|<name> <spec>|...": "rtf previewmap" of each (spec: default, preset:<built-in name>, set:...),
# no world needed, PREVIEWMAP_ZOOM blocks per pixel (16); PNGs and the lines go to run/previewmap-<loader>/.
# ISLANDS=1 with PRESET=set:island().enableArchipelago=true;... what the land of the islands is made of (run/islands-<loader>.txt, .png,
# #38); ISLANDS_REF=<file> says what differs from that run (tools/compareislands.py). With SKIP_SELFTEST=1 SKIP_STRUCTURES=1 about 1 minute.
# COASTS=1 what the shores are ("rtf coasts", #38, #40): coast biomes, beaches on steep shores, stony shores, sand on slopes in real
# chunks at the steepest shores; in the vanilla export world too, the reference (run/coasts-<loader>-<rtf|vanilla>.txt).
# DUNES=<tiles> whether the dunes and the dry rivers lie on their desert, in this many tiles at the edges of deserts ("rtf dunes").
# BEACHES=<radius> how wide the beaches are, in the biomes of the chunks, and why the shores have none ("rtf beaches"), in both worlds.
# STREAMSFLOW=1 the water of the rivers flows downstream ("rtf streamsflow", #47; MODS=streams-reflowing, or riverCurrent=on in
# run/server-<loader>/config/reterraforged/rivers.conf): run/streamsflow-<loader>.txt.
# TILECACHE=1 biomes, surface heights and the structure rule asked before and after the tile is cached must agree.
# BIOMESHARE=1|"<step> <radius>" the share of the land each biome has, in both worlds ("rtf biomeshare", run/biomeshare-<loader>-<rtf|vanilla>.txt),
# also by the height above the sea (#52).
# SNOWSLOPE=<spots> snow on steep cold ground on chunk edges against inside ("rtf snowslope", run/snowslope-<loader>/).
# SNOWCLIMATE="<x> <z>" with PRESET=preset:Realistic: snow by climate and height around that place ("rtf snowclimate", #79).
# MONUMENTS=<radius> the ocean monuments against the ocean, in both worlds ("rtf monuments", #80).
# SEAFLOOR="<radius> <preset>|<radius> <preset>..." the sea of presets (shelf, depths) and maps of it (run/server-<loader>/seafloor-*.png, "rtf seafloor").
# PLACES="atoll oasis" the nearest one built: blocks, biomes, leaks, a map (run/server-<loader>/rtf-place-*.png, "rtf places").
# HANGING="minecraft:badlands ..." blocks that hang in the air where the biome is ("rtf hanging").
# MODCOMPAT="structures 250|mobs 400|live 400" with MODS=...: the structures, natural spawns and blocks ("blocks 400": ores, plants, stones) of mods ("rtf modcompat <what> <radius in chunks>",
# run/modcompat-<loader>-<rtf|vanilla>-<what>.txt); the same with NOPRESET=1, then tools/comparemods.py.
# SNOWLINE=1 with PRESET=set:miscellaneous().snowLine.enabled=true;...: the snow above the line ("rtf snowline", also in the self test).
# SNOWHEIGHTS=1 how high the mountains of each climate are in the presets with a snow line ("rtf snowheights", #79).
# HIGHGROUND=<spots> what the flat high ground is made of (rock, soil, snow, trees, biomes) by its height above the sea ("rtf highground", #52).
# VOLCANOES=1 with PRESET=set:miscellaneous().volcanoBiomeUsage=1;terrain().volcano.weight=5: what the volcanoes are made of, by their
# parts and height ("rtf volcanoes", #76).
# SURFACEMAPS="<biome> ..." ("<biome>/steep": its steepest place) maps of the ground and trees from above where each biome is (run/surfacemap-<loader>/).
# SURFACEMAP_AREA="<chunks> [<x> <z>]" how big (12) and where instead.
# GROUNDCOVER=1|"forest plains"|villages fallen trees and boulders in new chunks of several biomes, or of these ("rtf groundcover").
# ORES=1 with PRESET=set:world().properties.worldDepth=256;world().properties.oresFollowDepth=true: the ores below y -64 ("rtf ores", #72).
# OCEANFORMS=1|<radius> sea stacks and ice floes against the blocks of built chunks ("rtf oceanforms", #51, run/oceanforms-<loader>-*.png).
# SNOWGRID="<biome> ..." snow layers on chunk edges against inside where each biome is (run/snowgrid-<loader>/, #28).
# VEGETATION=1|"<biome> ..." trees, empty ground and plants per biome ("rtf vegetation", #37, run/vegetation-<loader>.txt, maps in run/vegetation-<loader>/).
# VEGETATION_CHUNKS=<n> with a list of biomes: n x n chunks each (16); a bigger sample for a small change.
# LOCATE="<structure id> ..." "locate structure" for each, after the world starts: the nearest one or none.
# LOCATE_AT="x,z ..." the searches start at these places, not the spawn; it counts the places that found one.
# FAULT=ticket|block an exception in a tile's generation thread ("rtf fault"): the cache, then under a chunk made in the background or one the
# server thread waits for; the process must end by itself.
# MAX_TICK_TIME=<ms> the server's watchdog (vanilla's default is 60000); without it -1, no watchdog.
# VANILLA_CLIENT=1 a client without any mod joins the world first (tools/vanillaclient.sh, macOS).
# EXTRA_JVM="..." more JVM arguments for the server.
# CONFIG_DIR=<folder> copies a modpack's config/ into the server (keep such runs in their own checkout: it stays).
# MOD_JAR=<jar> (one loader) runs that jar instead of the newest build (a release's: the reference of FINGERPRINT_REF).
# NEOFORGE=<version> the NeoForge server's (default: gradle.properties' neoforge_version), e.g. for a mod that needs a newer one.
# FABRIC_LOADER=<version> FABRIC_API=<version> the Fabric server's (default: gradle.properties' fabric_*_test_version).
# LEGACY_FABRIC_API=<version> the Fabric API the old release of LEGACY runs on (default: gradle.properties'
# fabric_api_legacy_test_version, else FABRIC_API): a newer Fabric API can break an old release (#44: 0.0.32 on 26.3 with
# Fabric API 0.166+), and then the old world is never made.
# Works in bash on macOS / Linux and in Git Bash on Windows. JAVA=... overrides the java binary (JDK 21).
# eula=true: the Minecraft EULA is accepted for these local test servers.
{ # parsed as a whole before running, so editing this file during a run is safe
cd "$(dirname "$0")/.."
LOADERS=${*:-"neoforge fabric"}
prop() { grep "^$1=" gradle.properties | cut -d= -f2- | tr -d '
'; }
MC=$(prop minecraft_version)
NEOFORGE=${NEOFORGE:-$(prop neoforge_version)}
# the Fabric server runs the newest loader and Fabric API (fabric_*_test_version: current C2ME and Regions Unexplored
# need them), not the ones the mod is built against and requires (fabric_*_version: the minimum, CI checks it apart);
# FABRIC_LOADER= / FABRIC_API= override both
FABRIC_LOADER=${FABRIC_LOADER:-$(prop fabric_loader_test_version)}
FABRIC_LOADER=${FABRIC_LOADER:-$(prop fabric_loader_version)}
FABRIC_API=${FABRIC_API:-$(prop fabric_api_test_version)}
FABRIC_API=${FABRIC_API:-$(prop fabric_api_version)}
LEGACY_FABRIC_API=${LEGACY_FABRIC_API:-$(prop fabric_api_legacy_test_version)}
LEGACY_FABRIC_API=${LEGACY_FABRIC_API:-$FABRIC_API}
# fabric_api_jar <version>: the Fabric API jar of that version for this Minecraft version, cached in run/fabric-api
fabric_api_jar() {
    local f="run/fabric-api/fabric-api-$1.jar"
    if [ ! -s "$f" ]; then
        mkdir -p run/fabric-api
        curl -fsSL -o "$f" "https://cdn.modrinth.com/data/P7dR8mSH/versions/$(curl -fsSL "https://api.modrinth.com/v2/project/fabric-api/version?game_versions=%5B%22$MC%22%5D&loaders=%5B%22fabric%22%5D" | $PY -c 'import json,sys; v=[x for x in json.load(sys.stdin) if x["version_number"]=="'$1'"]; print(v[0]["id"]+"/"+v[0]["files"][0]["filename"])')" || { rm -f "$f"; return 1; }
    fi
    echo "$f"
}
# MOD_JAR=<jar> (one loader): this jar instead of the newest build, e.g. a release's for a reference to compare with
if [ -n "$MOD_JAR" ]; then
    [ "$(echo $LOADERS | wc -w)" -eq 1 ] || { echo "MOD_JAR= takes one loader, not: $LOADERS"; exit 1; }
    [ -f "$MOD_JAR" ] || { echo "MOD_JAR=$MOD_JAR: no such file"; exit 1; }
fi
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) WIN=1; ARGS_FILE=win_args.txt ;; *) WIN=; ARGS_FILE=unix_args.txt ;; esac
# Git Bash has no pgrep and pkill (FAULT, VEGETATION and LOCATE ask whether the server still runs: without them "ended" came out
# as a PASS after 1 s): the same through PowerShell, java processes by a part of their command line
if [ -n "$WIN" ] && ! command -v pgrep > /dev/null 2>&1; then
    winjava() { PAT="$1" powershell -NoProfile -Command '$p=$env:PAT; Get-CimInstance Win32_Process | Where-Object { $_.Name -like "java*" -and $_.CommandLine -and $_.CommandLine.Contains($p) } | ForEach-Object { $_.ProcessId }' | tr -d '
'; }
    pgrep() { [ "$1" = "-f" ] && shift; local pids; pids=$(winjava "$1"); [ -n "$pids" ] && echo "$pids"; }
    pkill() { while [ "${1#-}" != "$1" ]; do shift; done; local p; for p in $(winjava "$1"); do taskkill //F //PID "$p" > /dev/null 2>&1; done; }
fi
if [ -z "$JAVA" ]; then
    if [ -n "$JAVA_HOME" ]; then JAVA="$JAVA_HOME/bin/java"
    elif [ -x /opt/homebrew/opt/openjdk@21/bin/java ]; then JAVA=/opt/homebrew/opt/openjdk@21/bin/java
    else JAVA=java; fi
fi
PY=$(command -v python3 >/dev/null && python3 -c '' 2>/dev/null && echo python3 || echo python)
# a modpack with Biomes O' Plenty and the like gets 4 GB (the biome mod test after the structure test filled 3 GB on
# Fabric), the mod alone 3 GB
# VEGETATION: the chunks of its biomes are still in memory when the self test starts (out of memory on Fabric with 3G)
HEAP=${HEAP:-$([ -n "$MODS$VEGETATION" ] && echo 4G || echo 3G)}
PORT=${PORT:-25599}  # another port lets two checkouts test at the same time
TAG=$(pwd | cksum | cut -d' ' -f1)  # marks this checkout's server processes (a number: MSYS rewrites path-like args)
FAILS=0

# start_server <dir> <log>: starts "${start[@]}" in <dir>, console input from <dir>/console.in
start_server() {
    : > "$1/console.in"; : > "$1/$2"
    (cd "$1" && { tail -f console.in & echo $! > tail.pid; wait; } | "${start[@]}" > "$2" 2>&1) &
    pid=$!
}

# kills this checkout's test servers still running (also ones left over from an interrupted run)
kill_servers() {
    if [ -n "$WIN" ]; then
        powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"CommandLine like '%rtf.run=$TAG %'\" | ForEach-Object { Stop-Process -Id \$_.ProcessId -Force }" 2>/dev/null
    else
        pkill -f "rtf.run=$TAG " 2>/dev/null
    fi
}

# stop_server <dir> <log>: "stop", waits until the worlds are saved, cleans up
stop_server() {
    echo "stop" >> "$1/console.in"
    wait_for "$1/$2" 'All dimensions are saved' 90 && sleep 3
    kill "$(cat "$1/tail.pid")" 2>/dev/null
    kill_servers
    wait $pid 2>/dev/null
}

# wait_for <file> <regex> <seconds>; hang watchdog (modding-kb testing/hang-watchdog.md): before the server is up
# ("Done ("), a log that stops growing for $STALL seconds (default 90) once the server runs is a hang -> HUNG, fail.
# After that silence is normal (a server waiting for commands, the self test's long forest search)
wait_for() {
    local last=-1 quiet=0 size
    for i in $(seq 1 "$3"); do
        grep -q "$2" "$1" && return 0
        grep -q 'Crash report\|Failed to start\|Exception in server tick loop\|Error executing task\|Mixin apply.*failed' "$1" && return 1
        if ! grep -q 'Done (' "$1"; then
            size=$(wc -c < "$1" 2>/dev/null || echo 0)
            if [ "$size" != "$last" ]; then last=$size; quiet=0
            elif [ $((quiet += 1)) -ge "${STALL:-90}" ] && grep -qE 'Server thread|main/' "$1"; then
                echo "HUNG: $(basename "$1") wrote nothing for ${STALL:-90}s before the server was up. Last lines:" | tee -a "$1"
                grep -vE '^\s*$' "$1" | tail -4 | cut -c1-300
                return 1
            fi
        fi
        sleep 1
    done
    return 1
}

# one run per checkout: a second run would start its servers in the same folders
mkdir -p run
if ! mkdir run/.servertest.lock 2>/dev/null; then
    if kill -0 "$(cat run/.servertest.lock/pid 2>/dev/null)" 2>/dev/null; then echo "servertest.sh is already running in this checkout"; exit 1; fi
fi
echo $$ > run/.servertest.lock/pid
trap 'rm -rf run/.servertest.lock' EXIT

[ -z "$FINGERPRINT$FINGERPRINT_REF" ] || EXTRA_JVM="$EXTRA_JVM -Dmax.bg.threads=1"
[ -z "$FAULT" ] || EXTRA_JVM="$EXTRA_JVM -Drtf.faulttest=true"
kill_servers
for loader in $LOADERS; do
    dir=run/server-$loader
    mkdir -p "$dir/mods"
    case $loader in
        neoforge)
            if [ ! -f "$dir/libraries/net/neoforged/neoforge/$NEOFORGE/$ARGS_FILE" ]; then
                curl -fsSL -o run/neoforge-installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$NEOFORGE/neoforge-$NEOFORGE-installer.jar"
                (cd "$dir" && "$JAVA" -jar ../neoforge-installer.jar --installServer > installer.log 2>&1)
            fi
            jar=${MOD_JAR:-$(ls -t neoforge/build/libs/reterraforged-*-neoforge-*.jar | head -1)}
            start=("$JAVA" -Drtf.selftest=true "-Drtf.run=$TAG" -Xmx$HEAP $EXTRA_JVM @libraries/net/neoforged/neoforge/$NEOFORGE/$ARGS_FILE nogui) ;;
        fabric)
            # the installed loader and Fabric API pair (see FABRIC_LOADER above) is remembered and replaced when it differs
            if [ ! -f "$dir/fabric-server-launch.jar" ] || [ "$(cat "$dir/fabric-versions.txt" 2>/dev/null)" != "$FABRIC_LOADER $FABRIC_API" ]; then
                rm -f "$dir/fabric-server-launch.jar" "$dir/mods/fabric-api.jar"; rm -rf "$dir/.fabric"
                curl -fsSL -o "$dir/fabric-server-launch.jar" "https://meta.fabricmc.net/v2/versions/loader/$MC/$FABRIC_LOADER/1.0.1/server/jar"
                echo "$FABRIC_LOADER $FABRIC_API" > "$dir/fabric-versions.txt"
            fi
            # every run (from the cache): a LEGACY run that was cut off may have left the old release's Fabric API
            cp "$(fabric_api_jar "$FABRIC_API")" "$dir/mods/fabric-api.jar" || { echo "no Fabric API $FABRIC_API for $MC"; FAILS=$((FAILS+1)); continue; }
            jar=${MOD_JAR:-$(ls -t fabric/build/libs/reterraforged-*-fabric-*.jar | head -1)}
            start=("$JAVA" -Drtf.selftest=true "-Drtf.run=$TAG" -Xmx$HEAP $EXTRA_JVM -jar fabric-server-launch.jar nogui) ;;
    esac
    rm -f "$dir"/mods/reterraforged-*.jar
    # under a reterraforged- name: a MOD_JAR named otherwise stayed in mods/ beside the next run's jar
    name=$(basename "$jar"); [[ "$name" == reterraforged-* ]] || name="reterraforged-$name"
    cp "$jar" "$dir/mods/$name"
    bash tools/extramods.sh $loader "$dir/mods" $MODS || { FAILS=$((FAILS+1)); continue; }
    # CONFIG_DIR=<folder>: a modpack's config/ over the server's (its ReTerraForged performance.conf left out: made for
    # another machine)
    if [ -n "$CONFIG_DIR" ]; then
        mkdir -p "$dir/config"; cp -R "$CONFIG_DIR"/. "$dir/config/"; rm -f "$dir/config/reterraforged/performance.conf"
    fi
    echo "eula=true" > "$dir/eula.txt"
    # pause-when-empty-seconds (1.21.2+, 60 by default): a server with no one on it stops ticking, entities too
    props="online-mode=false\nserver-port=$PORT\nlevel-seed=${SEED:-20261013}\nspawn-protection=0\nmax-players=5\nmax-tick-time=${MAX_TICK_TIME:--1}\nwhite-list=false\npause-when-empty-seconds=0\n"

    # pass 1: export the preset datapack
    rm -rf "$dir/world-export" "$dir/reterraforged-preset.zip"
    printf "${props}level-name=world-export\n" > "$dir/server.properties"
    start_server "$dir" export.log
    if wait_for "$dir/export.log" 'Done (' 600; then
        echo "rtf exportpreset${PRESET:+ $PRESET}" >> "$dir/console.in"
        wait_for "$dir/export.log" '\[RTF\] \(exported\|preset export failed\)' 300
        if [ -n "$MODS" ]; then
            echo "rtf biomemods" >> "$dir/console.in"
            wait_for "$dir/export.log" 'RTF biomemods\] \(vanilla\|FAIL\)' 1200
        fi
        if [ -n "$BIOMESHARE" ]; then
            rm -f "$dir/rtf-biomeshare-vanilla.txt"
            echo "rtf biomeshare$([ "$BIOMESHARE" = 1 ] || echo " $BIOMESHARE")" >> "$dir/console.in"
            wait_for "$dir/export.log" 'RTF biomeshare\] \(vanilla\|FAIL\)' 1200
            grep -o 'RTF biomeshare\] [vF].*' "$dir/export.log" | tail -1 | sed 's/^/  /'
            cp "$dir/rtf-biomeshare-vanilla.txt" "run/biomeshare-$loader-vanilla.txt" 2>/dev/null
        fi
        if [ -n "$MONUMENTS" ]; then
            echo "rtf monuments $MONUMENTS" >> "$dir/console.in"
            wait_for "$dir/export.log" 'RTF monuments\] .*radius' 600
        fi
        if [ -n "$COASTS" ]; then
            rm -f "$dir/rtf-coasts-vanilla.txt"
            echo "rtf coasts" >> "$dir/console.in"
            wait_for "$dir/export.log" 'RTF coasts\] \(vanilla\|FAIL\)' 900
            grep -o 'RTF coasts\] [vF].*' "$dir/export.log" | tail -1 | cut -c1-1200 | sed 's/^/  /'
            cp "$dir/rtf-coasts-vanilla.txt" "run/coasts-$loader-vanilla.txt" 2>/dev/null
        fi
        if [ -n "$BEACHES" ]; then
            echo "rtf beaches $BEACHES" >> "$dir/console.in"
            wait_for "$dir/export.log" 'RTF beaches\] \(vanilla\|FAIL\)' 600
            grep -o 'RTF beaches\] [vF].*' "$dir/export.log" | tail -1 | sed 's/^/  /'
        fi
    fi
    stop_server "$dir" export.log
    if [ ! -f "$dir/reterraforged-preset.zip" ]; then
        echo "$loader: preset export failed"; grep -m8 -E "Exception|ERROR|RTF" "$dir/export.log"; FAILS=$((FAILS+1)); continue
    fi

    # LEGACY=<old version> (e.g. 0.0.9): a world made by that release of the mod with its own preset datapack, then the
    # same world opened with this build, and pass 2 makes a new world with that old preset on this build: the chunks
    # the old version generated and the ones this build generates must have the same ground (no seams in old worlds)
    legacy=PASS
    if [ -n "$LEGACY" ]; then
        old="run/legacy/$LEGACY"; mkdir -p "$old"
        rel="https://github.com/Vladeezyy/reterraforged/releases/download/v$LEGACY-$MC"
        oldjar="$old/reterraforged-$LEGACY-$loader-$MC.jar"
        [ -s "$oldjar" ] || curl -fsSL -o "$oldjar" "$rel/reterraforged-$LEGACY-$loader-$MC.jar"
        [ -s "$old/preset.zip" ] || curl -fsSL -o "$old/preset.zip" "$rel/reterraforged-preset-$MC.zip"
        rm -rf "$dir/world-legacy"; mkdir -p "$dir/world-legacy/datapacks"; cp "$old/preset.zip" "$dir/world-legacy/datapacks/"
        printf "${props}level-name=world-legacy\n" > "$dir/server.properties"
        rm -f "$dir"/mods/reterraforged-*.jar; cp "$oldjar" "$dir/mods/"
        if [ $loader = fabric ] && [ "$LEGACY_FABRIC_API" != "$FABRIC_API" ]; then
            echo "  $LEGACY on Fabric API $LEGACY_FABRIC_API, this build on $FABRIC_API"
            cp "$(fabric_api_jar "$LEGACY_FABRIC_API")" "$dir/mods/fabric-api.jar"
        fi
        start_server "$dir" legacy-old.log
        if wait_for "$dir/legacy-old.log" 'Done (' 600; then
            # the old version generates the 81 chunks "rtf heights" reads (about 4 minutes faster than its self test,
            # whose forest check is slow); LEGACY_SELFTEST=1: its self test, for releases before "rtf heights" (0.0.17)
            if [ -n "$LEGACY_SELFTEST" ]; then
                echo "rtf selftest" >> "$dir/console.in"
                wait_for "$dir/legacy-old.log" 'RTF selftest\] \(PASS all\|FAIL [0-9]*/\)' 900
            else
                echo "rtf heights" >> "$dir/console.in"
                wait_for "$dir/legacy-old.log" 'RTF heights\]' 600
            fi
        fi
        stop_server "$dir" legacy-old.log
        [ $loader != fabric ] || [ "$LEGACY_FABRIC_API" = "$FABRIC_API" ] || cp "$(fabric_api_jar "$FABRIC_API")" "$dir/mods/fabric-api.jar"
        rm -f "$dir"/mods/reterraforged-*.jar "$dir/rtf-heights-legacy.txt"; cp "$jar" "$dir/mods/"
        # the old release did not make its world (it did not start): nothing to open, and a new one would not be its world
        if ! grep -qE 'RTF (heights|selftest)\]' "$dir/legacy-old.log"; then
            legacy="FAIL $LEGACY did not make its world (legacy-old.log)"
            grep -m3 -E 'Exception|ERROR|HUNG' "$dir/legacy-old.log" | cut -c1-300 | sed 's/^/  /'
        else
            start_server "$dir" legacy-new.log
            if wait_for "$dir/legacy-new.log" 'Done (' 600; then
                echo "rtf heights legacy" >> "$dir/console.in"
                wait_for "$dir/legacy-new.log" 'RTF heights\]' 300
            fi
            stop_server "$dir" legacy-new.log
            cp "$dir/rtf-heights-legacy.txt" "run/heights-legacy-$loader.txt" 2>/dev/null || legacy="FAIL no heights from the old world"
        fi
        cp "$old/preset.zip" "$dir/reterraforged-preset.zip"
    fi
    # PRESET_ZIP=<file>: pass 2 uses this preset datapack (for example the one a GUI world saved) instead of the export
    [ -z "$PRESET_ZIP" ] || cp "$PRESET_ZIP" "$dir/reterraforged-preset.zip"

    # pass 2: a new world with the preset, self-test
    rm -rf "$dir/world"
    mkdir -p "$dir/world/datapacks"
    # NOPRESET=1: the second world without the preset (vanilla generation), as a reference
    [ -n "$NOPRESET" ] || cp "$dir/reterraforged-preset.zip" "$dir/world/datapacks/"
    printf "${props}level-name=world\n" > "$dir/server.properties"
    start_server "$dir" console.log
    if ! wait_for "$dir/console.log" 'Done (' 600; then
        echo "$loader: server did not start"; grep -m5 -E "Exception|Error" "$dir/console.log"; FAILS=$((FAILS+1)); stop_server "$dir" console.log; continue
    fi
    # FAULT=ticket|block: an exception in a tile's generation thread (RTFFaultTest). This world is only for that: the run ends here
    if [ -n "$FAULT" ]; then
        echo "rtf fault" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF fault\] \(PASS\|FAIL\)' 120
        cached=$(grep -o 'RTF fault\] \(PASS\|FAIL\).*' "$dir/console.log" | tail -1 | cut -c1-300)
        echo "rtf fault $FAULT" >> "$dir/console.in"
        # the chunk system reports it and ends the game: the process must go away by itself, a host restarts it then
        crash=no; ended="FAIL still running ${FAULT_WAIT:-180} s after the failure"
        for i in $(seq 1 "${FAULT_WAIT:-180}"); do
            grep -q -- '---- Minecraft Crash Report ----' "$dir/console.log" && crash=yes
            pgrep -f "rtf.run=$TAG " > /dev/null || { ended="PASS after $i s"; break; }
            sleep 1
        done
        if [[ "$ended" == FAIL* ]]; then
            for p in $(pgrep -f "rtf.run=$TAG "); do "${JAVA%java}jstack" "$p" > "run/fault-$loader-$FAULT-jstack.txt" 2>&1; done
        fi
        # a stuck exit does not answer SIGTERM
        kill "$(cat "$dir/tail.pid")" 2>/dev/null; pkill -9 -f "rtf.run=$TAG " 2>/dev/null; wait $pid 2>/dev/null
        logged=$(grep -c 'RTF fault test: this tile fails on purpose' "$dir/console.log")
        echo "$loader: ${cached:-RTF fault] no result}"
        echo "  $FAULT: crash report in the log: $crash; the error in the log $logged times; the server ended: $ended"
        [[ "$cached" == *"] PASS"* && "$ended" == PASS* && "$logged" -gt 0 ]] || FAILS=$((FAILS+1))
        continue
    fi
    # VANILLA_CLIENT=1: a client without any mod joins this world and stays (tools/vanillaclient.sh)
    if [ -n "$VANILLA_CLIENT" ]; then
        vanilla=$(JAVA="$JAVA" bash tools/vanillaclient.sh "$dir" console.log "$PORT" "$loader" | tail -3)
        echo "$vanilla" | sed 's/^/  /'
        [[ "$vanilla" == *"] PASS"* ]] || FAILS=$((FAILS+1))
    fi
    # FINGERPRINT=1: the hash of every block and biome of chunks in several places (RTFFingerprint), first thing in the
    # new world; FINGERPRINT_REF=<file>: must be the same as that run's (a change of the code keeps the generation)
    fingerprint=PASS
    if [ -n "$FINGERPRINT" ] || [ -n "$FINGERPRINT_REF" ]; then
        rm -f "$dir/rtf-fingerprint.txt" "run/fingerprint-$loader.txt"
        echo "rtf fingerprint" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF fingerprint\]' 1200 && cp "$dir/rtf-fingerprint.txt" "run/fingerprint-$loader.txt" 2>/dev/null
        grep -o 'RTF fingerprint\].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
        [ -z "$FINGERPRINT_REF" ] || fingerprint=$($PY tools/comparefingerprint.py "$FINGERPRINT_REF" "run/fingerprint-$loader.txt")
    fi
    # SURFACEMAPS="<biome> ...": "rtf surfacemap <biome> 12" for each (the ground and the trees seen from above where the
    # biome is), the maps and their block counts copied to run/surfacemap-<loader>/
    if [ -n "$SURFACEMAPS" ]; then
        mkdir -p "run/surfacemap-$loader"
        for biome in $SURFACEMAPS; do
            echo "rtf surfacemap $biome ${SURFACEMAP_AREA:-12}" >> "$dir/console.in"
            wait_for "$dir/console.log" "RTF surfacemap\] [a-z]* $biome" 900
            grep -o "RTF surfacemap\] [a-z]* $biome.*" "$dir/console.log" | tail -1 | sed 's/^/  /'
            cp "$dir"/rtf-surfacemap-*-"${biome/:/_}".* "run/surfacemap-$loader/" 2>/dev/null
        done
    fi
    # SNOWCLIMATE="<x> <z>": snow and snowy mountain biomes next to warm land around that place, #79
    if [ -n "$SNOWCLIMATE" ]; then
        echo "rtf snowclimate $SNOWCLIMATE" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF snowclimate\] DONE' 600
        grep -o 'RTF snowclimate\] .*' "$dir/console.log" | sed 's/^/  /' | awk '!seen[$0]++'
    fi
    # MONUMENTS=<radius>: the ocean monuments against the ocean, in the vanilla export world too
    if [ -n "$MONUMENTS" ]; then
        echo "rtf monuments $MONUMENTS" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF monuments\] .*radius' 600
        grep -h -o 'RTF monuments\] .*' "$dir/export.log" "$dir/console.log" | sed 's/^/  /' | awk '!seen[$0]++'
    fi
    # SEAFLOOR="16000 preset:Default|16000 preset:Realistic": the shelf and the depths of the sea, with maps
    if [ -n "$SEAFLOOR" ]; then
        echo "$SEAFLOOR" | tr '|' '\n' | while read -r line; do echo "rtf seafloor $line" >> "$dir/console.in"; done
        echo "rtf seafloor 512 preset:Lite" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF seafloor\] preset:Lite radius 512' 600
        grep -o 'RTF seafloor\] .*' "$dir/console.log" | sed 's/^/  /' | grep -v 'radius 512:' | awk '!seen[$0]++'
    fi
    # MODCOMPAT="structures 250|mobs 400": the structures and natural spawns of the mods in the world
    while read -r compat; do
        [ -n "$compat" ] || continue
        echo "rtf modcompat $compat" >> "$dir/console.in"
        # live: a minute of the game at a place of every biome, as fast as the server can
        if [[ "$compat" == live* ]]; then
            wait_for "$dir/console.log" 'RTF modcompat\] live \(done\|FAIL\)' 300
            for i in $(seq 1 80); do
                echo "rtf modcompat next 8" >> "$dir/console.in"
                for t in $(seq 1 120); do [ "$(grep -c 'RTF modcompat\] next done' "$dir/console.log")" -ge "$i" ] && break; sleep 0.5; done
                grep -q 'RTF modcompat\] next done, end\|next FAIL' "$dir/console.log" && break
                echo "tick sprint 1200" >> "$dir/console.in"
                for t in $(seq 1 180); do [ "$(grep -ci 'sprint completed' "$dir/console.log")" -ge "$i" ] && break; sleep 0.5; done
            done
        fi
        wait_for "$dir/console.log" "RTF modcompat\\] ${compat% *} \\(done\\|FAIL\\)" 900
        grep -o "RTF modcompat\\] ${compat% *}.*" "$dir/console.log" | tail -1 | sed 's/^/  /'
        cp "$dir/rtf-modcompat-${compat% *}.txt" "run/modcompat-$loader-$([ -n "$NOPRESET" ] && echo vanilla || echo rtf)-${compat% *}.txt" 2>/dev/null
    done < <(echo "$MODCOMPAT" | tr '|' '\n')
    # PLACES="atoll oasis": the nearest atoll and oasis built
    for place in $PLACES; do
        echo "rtf places $place" >> "$dir/console.in"
        wait_for "$dir/console.log" "RTF places\\] $place" 300
        grep -o "RTF places\\] $place.*" "$dir/console.log" | tail -1 | sed 's/^/  /'
    done
    # HANGING="minecraft:badlands ...": blocks over the ground that touch nothing
    for biome in $HANGING; do
        echo "rtf hanging $biome" >> "$dir/console.in"
        wait_for "$dir/console.log" "RTF hanging\\] $biome" 300
        grep -o "RTF hanging\\] $biome.*" "$dir/console.log" | tail -1 | sed 's/^/  /'
    done
    # SNOWLINE=1: the snow of the mountain highest above the preset's snow line
    if [ -n "$SNOWLINE" ]; then
        echo "rtf snowline" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF snowline\] .*line=' 300
        grep -o 'RTF snowline\] .*' "$dir/console.log" | sed 's/^/  /' | awk '!seen[$0]++'
    fi
    # SNOWHEIGHTS=1: how high the mountains of each climate are in the presets with a snow line
    if [ -n "$SNOWHEIGHTS" ]; then
        echo "rtf snowheights" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF snowheights\] DONE' 300
        grep -o 'RTF snowheights\] .*' "$dir/console.log" | sed 's/^/  /' | awk '!seen[$0]++'
    fi
    # GROUNDCOVER=1: fallen trees and boulders (PRESET=set:miscellaneous().fallenTrees=1;miscellaneous().boulders=1)
    if [ -n "$GROUNDCOVER" ]; then
        echo "rtf groundcover$([ "$GROUNDCOVER" = 1 ] || echo " $GROUNDCOVER")" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF groundcover\] \(PASS\|FAIL\)' 600
        grep -o 'RTF groundcover\] .*' "$dir/console.log" | sed 's/^/  /' | sort -u
        grep -q 'RTF groundcover\] PASS' "$dir/console.log" || FAILS=$((FAILS+1))
    fi
    # ORES=1: ores in the new depth of a deeper world, #72
    if [ -n "$ORES" ]; then
        echo "rtf ores" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF ores\] \(PASS\|FAIL\|OFF\)' 600
        grep -o 'RTF ores\] .*' "$dir/console.log" | sed 's/^/  /' | sort -u
        grep -q 'RTF ores\] PASS' "$dir/console.log" || FAILS=$((FAILS+1))
    fi
    # OCEANFORMS=1|<radius>: the sea stacks and ice floes of the preset (PRESET=set:miscellaneous().seaStacks=1;...), #51
    if [ -n "$OCEANFORMS" ]; then
        echo "rtf oceanforms$([ "$OCEANFORMS" = 1 ] || echo " $OCEANFORMS")" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF oceanforms\] \(PASS\|FAIL\)' 600
        forms=$(grep -o 'RTF oceanforms\] \(PASS\|FAIL\).*' "$dir/console.log" | tail -1)
        echo "  ${forms:-RTF oceanforms] no result}"
        [[ "$forms" == *"] PASS"* ]] || FAILS=$((FAILS+1))
        for f in stacks ice; do cp "$dir/rtf-oceanforms-$f.png" "run/oceanforms-$loader-$f.png" 2>/dev/null; done
    fi
    # SNOWGRID="<biome> ...": "rtf snowgrid <biome> 12" for each (the snow layers on chunk edges against inside, #28),
    # the maps copied to run/snowgrid-<loader>/
    if [ -n "$SNOWGRID" ]; then
        mkdir -p "run/snowgrid-$loader"
        for biome in $SNOWGRID; do
            echo "rtf snowgrid $biome 12" >> "$dir/console.in"
            wait_for "$dir/console.log" "RTF snowgrid\] $biome" 900
            grep -o "RTF snowgrid\] $biome.*" "$dir/console.log" | tail -1 | sed 's/^/  /'
            cp "$dir"/rtf-snowgrid-"${biome/:/_}".png "run/snowgrid-$loader/" 2>/dev/null
        done
    fi
    # SWAMPS=1: where the swamp biomes are against the river valleys and the heights ("rtf swamps", #28), with MODS=...
    # the biome mods' swamps too; the table copied to run/swamps-<loader>.txt
    if [ -n "$SWAMPS" ]; then
        echo "rtf swamps" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF swamps\] [0-9F]' 1200
        grep -o 'RTF swamps\] [0-9F].*' "$dir/console.log" | tail -1 | cut -c1-400 | sed 's/^/  /'
        cp "$dir/rtf-swamps.txt" "run/swamps-$loader.txt" 2>/dev/null; cp "$dir/rtf-swamps.png" "run/swamps-$loader.png" 2>/dev/null
    fi
    if [ -n "$PREVIEWMAPS" ]; then
        mkdir -p "run/previewmap-$loader"; rm -f "run/previewmap-$loader"/*
        IFS='|' read -r -a maps <<< "$PREVIEWMAPS"
        for m in "${maps[@]}"; do
            seen=$(grep -c 'RTF previewmap\] ' "$dir/console.log")
            echo "rtf previewmap ${m%% *} ${PREVIEWMAP_ZOOM:-16} ${m#* }" >> "$dir/console.in"
            for i in $(seq 1 600); do [ "$(grep -c 'RTF previewmap\] ' "$dir/console.log")" -gt "$seen" ] && break; pgrep -f "rtf.run=$TAG " > /dev/null || break; sleep 1; done
            cp "$dir/rtf-previewmap-${m%% *}.png" "$dir/rtf-previewmap-${m%% *}-screen.png" "$dir/rtf-previewmap-${m%% *}-rivers.png" "run/previewmap-$loader/" 2>/dev/null
        done
        grep -o 'RTF previewmap\] .*' "$dir/console.log" | sed 's/ -> .*//' | tee "run/previewmap-$loader/previewmap.txt" | sed 's/^/  /'
    fi
    # ISLANDS=1: what the land of the islands is made of ("rtf islands", #38), the table copied to run/islands-<loader>.txt;
    # ISLANDS_REF=<file>: what differs from that run
    if [ -n "$ISLANDS" ] || [ -n "$ISLANDS_REF" ]; then
        rm -f "$dir/rtf-islands.txt" "$dir/rtf-islands.png" "run/islands-$loader.txt" "run/islands-$loader.png"
        echo "rtf islands" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF islands\] [0-9F]' 900
        grep -o 'RTF islands\] [0-9F].*' "$dir/console.log" | tail -1 | cut -c1-1200 | sed 's/^/  /'
        cp "$dir/rtf-islands.txt" "run/islands-$loader.txt" 2>/dev/null; cp "$dir/rtf-islands.png" "run/islands-$loader.png" 2>/dev/null
        [ -z "$ISLANDS_REF" ] || echo "  islands against $ISLANDS_REF: $($PY tools/compareislands.py "$ISLANDS_REF" "run/islands-$loader.txt")"
    fi
    # STREAMSFLOW=1: the rivers' water flows the way they run ("rtf streamsflow", #47, with MODS=streams-reflowing), the
    # table copied to run/streamsflow-<loader>.txt
    if [ -n "$STREAMSFLOW" ]; then
        rm -f "$dir/rtf-streamsflow.txt" "run/streamsflow-$loader.txt"
        echo "rtf streamsflow" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF streamsflow\] [0-9F]' 1800
        grep -o 'RTF streamsflow\] [0-9F].*' "$dir/console.log" | tail -1 | cut -c1-1200 | sed 's/^/  /'
        cp "$dir/rtf-streamsflow.txt" "run/streamsflow-$loader.txt" 2>/dev/null
    fi
    # FLOWMAP=<radius>: a map of the river current around the spawn ("rtf flowmap", #47), run/flowmap-<loader>.png and .txt
    if [ -n "$FLOWMAP" ]; then
        rm -f "$dir/rtf-flowmap.txt" "$dir/rtf-flowmap.png"
        echo "rtf flowmap $FLOWMAP" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF flowmap\] [0-9F]' 900
        grep -o 'RTF flowmap\] [0-9F].*' "$dir/console.log" | tail -1 | cut -c1-600 | sed 's/^/  /'
        cp "$dir/rtf-flowmap.txt" "run/flowmap-$loader.txt" 2>/dev/null; cp "$dir/rtf-flowmap.png" "run/flowmap-$loader.png" 2>/dev/null
    fi
    # COASTS=1: the shores ("rtf coasts", #38, #40), the table copied to run/coasts-<loader>-rtf.txt
    if [ -n "$COASTS" ]; then
        rm -f "$dir/rtf-coasts-rtf.txt" "run/coasts-$loader-rtf.txt"
        echo "rtf coasts" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF coasts\] \(rtf\|FAIL\)' 900
        grep -o 'RTF coasts\] [rF].*' "$dir/console.log" | tail -1 | cut -c1-1200 | sed 's/^/  /'
        cp "$dir/rtf-coasts-rtf.txt" "run/coasts-$loader-rtf.txt" 2>/dev/null
    fi
    # DUNES=<tiles>: whether the dunes and the dry rivers lie on their desert ("rtf dunes")
    if [ -n "$DUNES" ]; then
        echo "rtf dunes $DUNES" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF dunes\] [0-9F]' 600
        grep -o 'RTF dunes\] .*' "$dir/console.log" | tail -1 | sed 's/^/  /'
    fi
    # BEACHES=<radius>: how wide the beaches are ("rtf beaches")
    if [ -n "$BEACHES" ]; then
        echo "rtf beaches $BEACHES" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF beaches\] \(rtf\|FAIL\)' 600
        grep -o 'RTF beaches\] [rF].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
    fi
    # TILEBENCH=<tiles>: the generator's time per tile ("rtf tilebench", RTFTileBench), without Minecraft's generation
    if [ -n "$TILEBENCH" ]; then
        echo "rtf tilebench $TILEBENCH" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF tilebench\] [0-9]' 1200
        grep -o 'RTF tilebench\] [0-9].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
    fi
    # TILECACHE=1: whether the lookups outside a chunk's own terrain depend on the tile cache ("rtf tilecache", RTFTileCacheTest)
    if [ -n "$TILECACHE" ]; then
        echo "rtf tilecache" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF tilecache\] [0-9]' 1200
        grep -o 'RTF tilecache\] [0-9].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
    fi
    # BIOMESHARE=1|"<step> <radius>": the share of the land each biome has at the surface ("rtf biomeshare", from the
    # generator and the biome source on a grid, 128 blocks apart within 16384 by default; no chunk built), in the vanilla
    # export world too: run/biomeshare-<loader>-<rtf|vanilla>.txt
    if [ -n "$BIOMESHARE" ] && [ -z "$NOPRESET" ]; then
        rm -f "$dir/rtf-biomeshare-rtf.txt"
        echo "rtf biomeshare$([ "$BIOMESHARE" = 1 ] || echo " $BIOMESHARE")" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF biomeshare\] \(rtf\|FAIL\)' 1200
        grep -o 'RTF biomeshare\] [rF].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
        cp "$dir/rtf-biomeshare-rtf.txt" "run/biomeshare-$loader-rtf.txt" 2>/dev/null
    fi
    # HIGHGROUND=<spots>: what the flat high ground is made of, by its height above the sea ("rtf highground", #52):
    # run/highground-<loader>.txt
    if [ -n "$HIGHGROUND" ] && [ -z "$NOPRESET" ]; then
        rm -f "$dir/rtf-highground-rtf.txt"
        echo "rtf highground $HIGHGROUND" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF highground\] \(rtf\|FAIL\)' 1500
        grep -o 'RTF highground\] [rF].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
        cp "$dir/rtf-highground-rtf.txt" "run/highground-$loader.txt" 2>/dev/null
    fi
    # VOLCANOES=1: the blocks of the six nearest volcanoes ("rtf volcanoes", #76)
    if [ -n "$VOLCANOES" ] && [ -z "$NOPRESET" ]; then
        echo "rtf volcanoes" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF volcanoes\] \(PASS\|FAIL\)' 600
        grep -o 'RTF volcanoes\] .*' "$dir/console.log" | cut -c1-200 | sed 's/^/  /'
        grep -q 'RTF volcanoes\] PASS' "$dir/console.log" || FAILS=$((FAILS + 1))
    fi
    # SNOWSLOPE=<spots>: snow on steep ground of cold biomes on chunk edges against inside ("rtf snowslope"), the maps in
    # run/snowslope-<loader>/
    if [ -n "$SNOWSLOPE" ]; then
        rm -f "$dir"/rtf-snowslope-*.png
        echo "rtf snowslope $SNOWSLOPE" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF snowslope\] [0-9F]' 1500
        grep -o 'RTF snowslope\] [0-9F].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
        mkdir -p "run/snowslope-$loader"; rm -f "run/snowslope-$loader"/*.png
        cp "$dir"/rtf-snowslope-*.png "run/snowslope-$loader/" 2>/dev/null
    fi
    # VEGETATION=1 or VEGETATION="<biome> ...": trees, empty ground and plants per biome ("rtf vegetation", #37), first thing
    # in the new world: the time it reports is that of new chunks
    if [ -n "$VEGETATION" ]; then
        if [ "$VEGETATION" = 1 ]; then cmds=("rtf vegetation"); else cmds=(); for b in $VEGETATION; do cmds+=("rtf vegetation $b ${VEGETATION_CHUNKS:-16}"); done; fi
        for c in "${cmds[@]}"; do
            seen=$(grep -c 'RTF vegetation\] done' "$dir/console.log")
            echo "$c" >> "$dir/console.in"
            for i in $(seq 1 1800); do [ "$(grep -c 'RTF vegetation\] done' "$dir/console.log")" -gt "$seen" ] && break; pgrep -f "rtf.run=$TAG " > /dev/null || break; sleep 1; done
        done
        grep -o 'RTF vegetation\] done.*' "$dir/console.log" | tail -1 | sed 's/^/  /'
        mkdir -p "run/vegetation-$loader"
        grep -o 'RTF vegetation\] minecraft.*' "$dir/console.log" | sed 's/^RTF vegetation\] //' > "run/vegetation-$loader.txt"
        cp "$dir"/rtf-vegetation-*.png "run/vegetation-$loader/" 2>/dev/null
    fi
    if [ -n "$SKIP_SELFTEST" ]; then
        line="RTF selftest] skipped (SKIP_SELFTEST=1), PASS all not checked"
    else
        echo "rtf selftest" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF selftest\] \(PASS all\|FAIL [0-9]*/\)' 900
        line=$(grep -o 'RTF selftest\] \(PASS all\|FAIL [0-9]*/\).*' "$dir/console.log" | tail -1)
    fi
    # the world's shape as a file (RTFWorldChecks.heights): compared between the loaders below, and with HEIGHTS_REF
    rm -f "$dir/rtf-heights.txt" "run/heights-$loader.txt"
    echo "rtf heights" >> "$dir/console.in"
    wait_for "$dir/console.log" 'RTF heights\]' 300 && cp "$dir/rtf-heights.txt" "run/heights-$loader.txt" 2>/dev/null
    # WEATHER=1: how much of the land snows instead of raining because of its height (RTFWorldChecks.weather)
    if [ -n "$WEATHER" ]; then
        echo "rtf weather" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF weather\]' 600
        grep -o 'RTF weather\].*' "$dir/console.log" | tail -1 | tee "run/weather-$loader.txt"
    fi
    # EXTREMES=1 (with PRESET=set:...seaLevel=...;...lavaLevel=...): bedrock and the levels of such a world
    extremes=PASS
    if [ -n "$EXTREMES" ]; then
        echo "rtf extremes" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF extremes\] \(PASS\|FAIL\)' 600
        extremes=$(grep -o 'RTF extremes\] \(PASS\|FAIL\).*' "$dir/console.log" | tail -1)
    fi
    # DUNGEONS=<N>: the dungeon spawners over N x N chunks (compare with NOPRESET=1)
    if [ -n "$DUNGEONS" ]; then
        echo "rtf dungeons $DUNGEONS" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF dungeons\]' 1800
        grep -o 'RTF dungeons\].*' "$dir/console.log" | tail -1 | sed 's/^/  /'
    fi
    # LOCATE="<structure id> ...": "locate structure" for each (structures of other mods), the answer from the log (not the
    # "Locating element ... took" line after it). LOCATE_AT="x,z ...": around each of these places instead of the spawn. A
    # search goes 100 placement cells out, so a spread structure is nearly always found: the distances say how rare it is
    if [ -n "$LOCATE" ]; then
        for s in $LOCATE; do
            found=0; n=0; dists=""
            for at in ${LOCATE_AT:-spawn}; do
                seen=$(grep -F "$s" "$dir/console.log" | grep -vc 'Locating element')
                if [ "$at" = spawn ]; then echo "locate structure $s" >> "$dir/console.in"; else echo "execute positioned ${at%,*} 64 ${at#*,} run locate structure $s" >> "$dir/console.in"; fi
                for i in $(seq 1 600); do [ "$(grep -F "$s" "$dir/console.log" | grep -vc 'Locating element')" -gt "$seen" ] && break; pgrep -f "rtf.run=$TAG " > /dev/null || break; sleep 1; done
                answer=$(grep -F "$s" "$dir/console.log" | grep -v 'Locating element' | tail -1 | sed 's/.*\]: //')
                n=$((n+1)); [[ "$answer" == *"nearest"* ]] && found=$((found+1))
                dists="$dists $(echo "$answer" | sed -n 's/.*(\([0-9]*\) blocks away).*/\1/p')"
                echo "  locate $s at $at: $answer ($i s)"
            done
            median=$(echo $dists | tr ' ' '\n' | grep . | sort -n | awk '{a[NR]=$1} END {print NR ? a[int((NR+1)/2)] : "-"}')
            echo "  locate $s: found from $found of $n places, median distance $median"
        done
    fi
    # every overworld structure near the spawn, built and checked (RTFStructureTest); SKIP_STRUCTURES=1 for quick runs
    if [ -n "$SKIP_STRUCTURES" ]; then
        structures="RTF structures] PASS (skipped)"
    else
        echo "rtf structures" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF structures\] \(PASS\|FAIL\)' 1200
        structures=$(grep -o 'RTF structures\] \(PASS\|FAIL\).*' "$dir/console.log" | tail -1 | cut -c1-400)
    fi
    # NOPRESET=1: a vanilla world, nothing to compare the other mods' biomes with
    if [ -n "$MODS" ] && [ -z "$NOPRESET" ]; then
        echo "rtf biomemods" >> "$dir/console.in"
        wait_for "$dir/console.log" 'RTF biomemods\] \(rtf\|FAIL\)' 1200
    fi
    stop_server "$dir" console.log
    # not the mod: NeoForge 21.11+ on Windows logs failed netty epoll/kqueue native probes when the network starts;
    # a class a mixin plugin of another mod looks for and does not need (mostly client classes, other mods; on a NeoForge
    # server C2ME's client module names client classes, which the dist cleaner refuses with an ERROR line); Biomes O' Plenty on a Fabric server: its boats without a data fixer;
    # 26.2+ reads system info with OSHI, which fails on Windows with broken performance counters (Perflib)
    noise='Error loading class: |No data fixer registered for|Yggdrasil|api\.minecraftservices\.com/publickeys|UnknownHostException: api\.minecraftservices\.com|SocketTimeoutException: Connect timed out|io\.netty\.channel\.(epoll|kqueue)|Only supported on (Linux|OSX/BSD)|oshi\.|Win32Exception|Perflib|for invalid dist DEDICATED_SERVER'
    errors=$(grep -E '/ERROR\]|Exception|Caused by' "$dir/console.log" | grep -vE "$noise" | grep -c .)
    # but a mixin of this mod that misses its target is one, whatever the class (a WARN line only)
    errors=$((errors + $(grep -cE '@Mixin target .* was not found .* from mod reterraforged' "$dir/console.log")))
    echo "$loader: ${line:-no result}; errors in log: $errors"
    echo "  ${structures:-RTF structures] no result}"
    [ -n "$EXTREMES" ] && echo "  ${extremes:-RTF extremes] no result}"
    # HEIGHTS_REF=<file> [HEIGHTS_MODE=heights|ground|all]: the same shape as another run (a world without other mods,
    # another version of the mod)
    if [ -n "$LEGACY" ] && [[ "$legacy" == PASS ]]; then
        legacy=$($PY tools/compareheights.py "run/heights-legacy-$loader.txt" "run/heights-$loader.txt" ground)
        echo "  a world of $LEGACY opened with this build, against a new one: $legacy"
    fi
    [ -z "$FINGERPRINT_REF" ] || echo "  generation against $FINGERPRINT_REF: $fingerprint"
    shape=PASS
    if [ -n "$HEIGHTS_REF" ]; then
        shape=$($PY tools/compareheights.py "$HEIGHTS_REF" "run/heights-$loader.txt" "${HEIGHTS_MODE:-heights}")
        echo "  world shape against $HEIGHTS_REF: $shape"
    fi
    grep -E '/ERROR\]|Exception' "$dir/console.log" | grep -vE "$noise" | sed 's/^\[[0-9:]*\] //' | cut -c1-160 | sort | uniq -c | sort -rn | head -8
    biomemods=PASS
    [ -n "$MODS" ] && [ -n "$NOPRESET" ] && echo "  biomes of other mods: not checked (NOPRESET=1)"
    if [ -n "$MODS" ] && [ -z "$NOPRESET" ]; then
        # the other mods' biomes as in a vanilla world with the same mods: at least 80 % of the biome kinds found
        # there, a share of the surface at least half as large, not more often under water, and their own surface
        # blocks in as many biomes (less 10 %)
        ref=$(grep -o 'RTF biomemods\] vanilla.*' "$dir/export.log" | tail -1)
        got=$(grep -o 'RTF biomemods\] rtf.*' "$dir/console.log" | tail -1)
        echo "  ${ref:-RTF biomemods] no vanilla result}"
        echo "  ${got:-RTF biomemods] no result}"
        biomemods=$($PY -c '
import re, sys
def p(s):
    m = re.search(r"found=(\d+)/(\d+) share=([\d.]+) underwater=([\d.]+) surface=(\d+)/(\d+)", s)
    return [float(x) for x in m.groups()] if m else None
r, g = p(sys.argv[1]), p(sys.argv[2])
if not r or not g: print("FAIL no result"); sys.exit()
bad = []
if g[0] < 0.8 * r[0]: bad.append("fewer biome kinds")
if g[2] < 0.5 * r[2]: bad.append("smaller share")
if g[3] > r[3] + 10: bad.append("more under water")
if g[4] / max(1, g[0]) < r[4] / max(1, r[0]) - 0.1: bad.append("fewer own surfaces")
print("PASS" if not bad else "FAIL " + ", ".join(bad))' "$ref" "$got")
        echo "  biomes of other mods: $biomemods (tables: $dir/rtf-biomemods-*.txt)"
    fi
    # LEGACY: the self test judges the old preset (no bee nest tree before 0.0.12, forge: biome modifiers before 0.0.10), only the ground is compared
    [[ ( -n "$LEGACY" || -n "$SKIP_SELFTEST" || "$line" == *"PASS all"* ) && "$errors" == 0 && "$structures" == *"PASS"* && "$biomemods" == PASS && "$extremes" == *PASS* && "$shape" == PASS* && "$legacy" == PASS* && "$fingerprint" == PASS* ]] || FAILS=$((FAILS+1))
done
# both loaders on the same seed and preset: the same world (heights, ground and biomes)
if [[ " $LOADERS " == *" neoforge "* && " $LOADERS " == *" fabric "* && -f run/heights-neoforge.txt && -f run/heights-fabric.txt ]]; then
    parity=$($PY tools/compareheights.py run/heights-neoforge.txt run/heights-fabric.txt all)
    echo "NeoForge and Fabric: $parity"
    [[ "$parity" == PASS* ]] || FAILS=$((FAILS+1))
fi
echo; [ $FAILS = 0 ] && echo "ALL PASS" || { echo "$FAILS FAILED"; exit 1; }
exit 0
}
