#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
server="$tmp/Lavalink.jar"
if [[ -n "${LAVALINK_TEST_JAR:-}" ]]; then
  cp "$LAVALINK_TEST_JAR" "$server"
else
  curl --retry 2 -fsSL --max-time 180 https://github.com/lavalink-devs/Lavalink/releases/download/4.3.0/Lavalink.jar -o "$server"
fi
echo "bb1f0deb2439fa61d13fd7ac2eaf30ce4efa1f4d8cc622d5cacebdae019219ca  $server" | sha256sum -c -
version=$(sed -n 's/^version=//p' lavalink-plugins/sounds.properties)
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
jar="Sounds-$version.jar"
cmp "$jar" "maven/com/github/Piyush-exe125/sounds/$version/sounds-$version.jar"
unzip -qj "$server" 'BOOT-INF/lib/*.jar' -d "$tmp/lib"
cp="$jar:$(echo "$tmp"/lib/*.jar | tr ' ' ':')"
if [[ -n "${ECJ:-}" ]]; then
  java -jar "$ECJ" -17 -proc:none -cp "$cp" -d "$tmp" checks/YouTubeProbe.java
else
  javac --release 17 -proc:none -cp "$cp" -d "$tmp" checks/YouTubeProbe.java
fi
# Only publish probe summaries. Raw provider logs may contain temporary URLs or visitor data.
timeout 360 java -cp "$tmp:$cp" dev.sounds.YouTubeProbe 2>&1 | grep --line-buffered '^PROBE '
