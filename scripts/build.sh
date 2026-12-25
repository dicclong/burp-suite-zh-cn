#!/usr/bin/env bash
# 构建 SwingLocale.jar（要求 JDK 17+）
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
build="$root/build"
lib="$root/lib"
out_jar="$lib/SwingLocale.jar"

rm -rf "$build"
mkdir -p "$build" "$lib"

javac --release 17 -encoding UTF-8 -d "$build" "$root/src/SwingLocale.java"

cat > "$root/build-manifest.mf" <<'EOF'
Manifest-Version: 1.0
Premain-Class: SwingLocale
Main-Class: SwingLocale
EOF

jar cfm "$out_jar" "$root/build-manifest.mf" -C "$build" .
rm -f "$root/build-manifest.mf"
echo "已生成: $out_jar"