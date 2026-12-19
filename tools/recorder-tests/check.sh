#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
project=$(cd ../.. && pwd)
mkdir -p "$project/build"
work=$(mktemp -d "$project/build/recorder-tests.XXXXXXXX")
export TMPDIR="$work" JAVA_TOOL_OPTIONS="-Djava.io.tmpdir=$work"
src="$project/app/src/main/java/com/xixi/nocos/hook/recorder"
mkdir -p "$work/core" "$work/controller"
javac --release 8 -d "$work/core" "$src"/{Hooks,Launch,Bindings,DexIndex,RecorderProfile,Controls,Motion,Morph,Shortcuts,GalleryHook,GalleryRoute,GalleryModel}.java $(find . -name '*.java' ! -path './controller/*')
for suite in LaunchTest ControlsTest MotionTest DragTest ShortcutTest GalleryModelTest MorphTest; do
 java -ea -cp "$work/core" com.xixi.nocos.hook.recorder.$suite
done
javac --release 8 -d "$work/controller" "$src"/{Hooks,Entry,Launch,Bindings,DexIndex,RecorderProfile,Shortcuts,GalleryHook,GalleryRoute,GalleryModel}.java $(find sim -name '*.java' ! -name 'LaunchTest.java' ! -name 'Handler.java') $(find controller -name '*.java') TestProfile.java
java -ea -cp "$work/controller" com.xixi.nocos.hook.recorder.ControllerTest
python3 buttons/check.py
