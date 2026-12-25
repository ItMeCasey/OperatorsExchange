#!/usr/bin/env bash
# OE_SELFTEST instead of MOD_SELFTEST, or the other mod would run its own test too.
# The headless self test on a real server. With the word armory, Operator's Armory runs beside the mod (its folder lies beside this one and is built).
# With theater and the path of its jar, Operator's Theater and Armory do, and only what searches and lies around is tested.
set -eu
cd "$(dirname "$0")/../neoforge-26.3"
more=()
run=run/selftest
if [ -n "${1:-}" ]; then
  oa=$(ls -t "${OE_ARMORY:-../../OperatorsArmory}"/neoforge-26.3/build/libs/oa-*.jar | head -1)
  arc=$(find "$HOME/.gradle/caches/modules-2/files-2.1/com.itmecasey/arceffects" -name 'arceffects-26.3-neoforge-*.jar' ! -name '*sources*' | sort -V | tail -1)
  more=("-PdevJars=$(cygpath -m "$(realpath "$oa")");$(cygpath -m "$arc")")
  run=run/selftest-armory
fi
if [ "${1:-}" = theater ]; then
  more=("${more[0]};$(cygpath -m "$(realpath "$2")")")
  run=run/selftest-theater
fi
mkdir -p "$run"
rm -rf "$run/world"
echo "eula=true" > "$run/eula.txt"
printf 'online-mode=false\nlevel-type=minecraft\\:flat\nspawn-protection=0\nmax-tick-time=-1\nserver-ip=127.0.0.1\nserver-port=8799\n' > "$run/server.properties"
OE_SELFTEST=1 OE_RUN="$run" bash "$HOME/.claude/tools/gradle-slot.sh" ./gradlew runServer -PdevTools "${more[@]}" --no-daemon > "$run/selftest.log" 2>&1 || true
grep -E "SELFTEST (FAIL|DONE)|error:|\.java:[0-9]+: |^\s+at com.itmecasey|Caused by|SELFTEST FAIL" "$run/selftest.log" | head -60
grep -c "SELFTEST PASS" "$run/selftest.log"
