#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../../.."
mkdir -p build
root="$PWD/build"
work=$(mktemp -d "$root/compatibility-check.XXXXXXXX")
export TMPDIR="$work" JAVA_TOOL_OPTIONS="-Djava.io.tmpdir=$work"
apk=$1
mkdir -p "$work/classes"
javac --release 8 -d "$work/classes" app/src/main/java/com/xixi/nocos/hook/recorder/{DexIndex,RecorderProfile}.java tools/recorder-tests/apk/ProfileCheck.java
java -ea -Xmx128m -cp "$work/classes" com.xixi.nocos.hook.recorder.ProfileCheck "$apk"
python3 tools/recorder-tests/apk/rename_fixture.py "$apk" "$work/fixture"
fixtures="$work/fixture/compat-test"
smali assemble "$fixtures/renamed-smali" -o "$fixtures/classes.dex"
(cd "$fixtures" && zip -q renamed-base.apk classes.dex)
for variant in renamed-split missing ambiguous; do
    smali assemble "$fixtures/$variant" -o "$fixtures/classes2.dex"
    (cd "$fixtures" && zip -q "$variant.apk" classes2.dex)
done
java -ea -Xmx128m -cp "$work/classes" com.xixi.nocos.hook.recorder.ProfileCheck "$fixtures/renamed-base.apk" "$fixtures/renamed-split.apk"
for variant in missing ambiguous; do
    java -ea -Xmx128m -cp "$work/classes" com.xixi.nocos.hook.recorder.ProfileCheck --reject "$fixtures/renamed-base.apk" "$fixtures/$variant.apk"
done
