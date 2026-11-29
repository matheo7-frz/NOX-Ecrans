#!/usr/bin/env bash
# Télécharge les mods nécessaires (Fabric 1.21.1) depuis Modrinth
set -euo pipefail
OUT="$1"; mkdir -p "$OUT"
API="https://api.modrinth.com/v2"
Q='game_versions=%5B%221.21.1%22%5D&loaders=%5B%22fabric%22%5D'
pick() { jq -c '([.[]|select(.version_type=="release")] + .)[0]'; }
dl() { local v="$1"; local url name
  url=$(echo "$v" | jq -r '(.files|map(select(.primary))[0] // .files[0]).url')
  name=$(echo "$v" | jq -r '(.files|map(select(.primary))[0] // .files[0]).filename')
  echo "-> $name"; curl -sSfL "$url" -o "$OUT/$name"; }

for slug in fabric-api mcef; do
  dl "$(curl -sSf "$API/project/$slug/version?$Q" | pick)"
done

# Iris + la version de Sodium qu'Iris demande
IRIS=$(curl -sSf "$API/project/iris/version?$Q" | pick)
dl "$IRIS"
SODIUM_ID=$(curl -sSf "$API/project/sodium" | jq -r .id)
SV=$(echo "$IRIS" | jq -r --arg s "$SODIUM_ID" '[.dependencies[]|select(.project_id==$s and .version_id!=null)][0].version_id // empty')
if [ -n "$SV" ]; then dl "$(curl -sSf "$API/version/$SV")"; else dl "$(curl -sSf "$API/project/sodium/version?$Q" | pick)"; fi
