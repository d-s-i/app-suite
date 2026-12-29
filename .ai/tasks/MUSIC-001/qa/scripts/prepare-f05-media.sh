#!/usr/bin/env bash
# Independent spoken fixtures for the public F05 procedure; no development assets.
set -euo pipefail
out=${1:?Provide an empty fixture directory}
speech=${ESPEAK:-espeak-ng}
mkdir -p "$out"
[[ -z $(ls -A "$out") ]] || { echo 'Fixture directory must be empty' >&2; exit 1; }
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
ffmpeg -v error -f lavfi -i 'color=c=0x344c70:s=256x256' -frames:v 1 -threads 1 "$work/cover.png"
encode() {
  local dest=$1 duration=$2 phrase=$3 title=${4:-$3} i remaining
  local -a chunks=() codec=() cover=()
  mkdir -p "$(dirname "$out/$dest")"
  for ((i=0;i<duration;i+=5)); do
    remaining=$((duration-i < 5 ? duration-i : 5))
    "$speech" -v fr -s 160 -w "$work/voice.wav" "$phrase. Repère $i."
    ffmpeg -y -v error -i "$work/voice.wav" -af apad -t "$remaining" "$work/marker-$i.wav"
    chunks+=("file '$work/marker-$i.wav'")
  done
  printf '%s\n' "${chunks[@]}" > "$work/concat"
  if [[ $dest == *.m4a ]]; then codec=(-c:a aac); else codec=(-c:a libmp3lame); fi
  if [[ $dest == 'Audiobooks/Atlas/01 - Départ.mp3' ]]; then
    cover=(-i "$work/cover.png" -map 0:a -map 1:v -c:v png -disposition:v attached_pic)
  fi
  ffmpeg -v error -f concat -safe 0 -i "$work/concat" "${cover[@]}" "${codec[@]}" \
    -metadata "title=$title" -metadata 'artist=Alice Martin' "$out/$dest"
  printf '%s — %ss — %s\n' "$dest" "$duration" "$phrase"
  ffprobe -v error -show_entries stream=codec_type,codec_name:format=duration -of compact "$out/$dest"
  ffmpeg -v error -xerror -i "$out/$dest" -f null -
}
encode 'Audiobooks/Atlas/01 - Départ.mp3' 40 'Atlas départ' '01 - Départ'
encode 'Audiobooks/Atlas/02 - Traversée.m4a' 50 'Atlas traversée' '02 - Traversée'
encode 'Audiobooks/Atlas/03 - Arrivée.mp3' 60 'Atlas arrivée' '03 - Arrivée'
encode 'Audiobooks/Atlas/Annexes/99 - Bonus.mp3' 20 'Annexe bonus'
encode 'Audiobooks/Racine.mp3' 20 'Fichier racine'
encode 'Audiobooks/Solo/01 - Livre.mp3' 20 'Livre solo'
encode 'Audiobooks/Neuf/01 - Première piste.mp3' 20 'Nouveau livre'
encode 'Audiobooks/Atlas/00 - Prologue.mp3' 30 'Atlas prologue'
encode 'Audiobooks/Pas commencé/01 - Départ.mp3' 5 'Pas commencé'
encode 'Audiobooks/En cours/01 - Départ.mp3' 20 'En cours'
encode 'Audiobooks/Terminé/01 - Départ.mp3' 5 'Livre terminé'
encode 'Music/A - Morceau.mp3' 90 'Piste musicale A'
encode 'Music/B - File.mp3' 90 'Piste musicale B'
