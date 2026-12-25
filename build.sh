#!/bin/sh
# Builds glassslabs-1.2.0.jar into ../mods, or into the folder given as argument 1. Run from Git Bash.
set -e
J="/c/Program Files/Eclipse Adoptium/jdk-21.0.11.10-hotspot/bin"
L="$APPDATA/PrismLauncher/libraries"
OUT="$(cd "${1:-../mods}" && pwd)"
cd "$(dirname "$0")"
TMP="$(cygpath -m "$(mktemp -d)")"
CP="$L/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-client.jar;$L/net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar;$L/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-universal.jar;$L/net/neoforged/fancymodloader/loader/4.0.45/loader-4.0.45.jar;$L/net/neoforged/bus/8.0.5/bus-8.0.5.jar;$L/net/neoforged/mergetool/2.0.0/mergetool-2.0.0-api.jar;$L/net/fabricmc/sponge-mixin/0.15.2+mixin.0.8.7/sponge-mixin-0.15.2+mixin.0.8.7.jar;$L/org/joml/joml/1.10.8/joml-1.10.8.jar;$L/org/slf4j/slf4j-api/2.0.1/slf4j-api-2.0.1.jar;$L/com/mojang/datafixerupper/8.0.16/datafixerupper-8.0.16.jar;$L/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar;$L/com/electronwill/night-config/core/3.8.3/core-3.8.3.jar"
for f in $(find "$L/com/mojang" -name "logging-*.jar" -o -name "authlib-*.jar" | head -4) $(find "$L/it/unimi" -name "fastutil-*.jar" | tail -1) $(find "$L/com/google/guava" -name "guava-*.jar" | tail -1); do CP="$CP;$f"; done
unzip -oq "$L/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-universal.jar" META-INF/jarjar/mixinextras-neoforge-0.5.5.jar -d "$TMP"
CP="$CP;$TMP/META-INF/jarjar/mixinextras-neoforge-0.5.5.jar"
# Fabric renderer API (MutableQuadView) ships inside Sodium
unzip -oq "$(ls ../mods/sodium-neoforge-*.jar | head -1)" "META-INF/jarjar/fabric-renderer-api-v1-*.jar" -d "$TMP"
CP="$CP;$(ls "$TMP"/META-INF/jarjar/fabric-renderer-api-v1-*.jar | head -1)"
mkdir -p "$TMP/pkg"
"$J/javac" -nowarn -proc:none --release 21 -cp "$CP" -d "$TMP/pkg" $(find src -name "*.java")
cp -r res/. "$TMP/pkg/"
python -I gen_assets.py "$TMP/pkg"
printf 'Manifest-Version: 1.0\nImplementation-Title: glassslabs\nImplementation-Version: 1.2.0\n' > "$TMP/manifest.txt"
(cd "$TMP/pkg" && "$J/jar" --create --file "$OUT/glassslabs-1.2.0.jar" --manifest "$TMP/manifest.txt" .)
rm -rf "$TMP"
echo "Built $OUT/glassslabs-1.2.0.jar"
