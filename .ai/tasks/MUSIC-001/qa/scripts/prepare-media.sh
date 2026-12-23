#!/usr/bin/env bash
# Original spoken fixtures, independent of the development acceptance assets.
set -euo pipefail
out=${1:?Provide an empty fixture directory}
speech=${ESPEAK:-espeak-ng}
mkdir -p "$out"
[[ -z $(ls -A "$out") ]] || { echo 'Fixture directory must be empty' >&2; exit 1; }
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$out"/{scope/Music/Album,scope/Download,formats,queue}
say() { "$speech" -s 140 -w "$work/$1.wav" "$2"; }
encode() { local dest=$1 phrase=$2; shift 2; say clip "$phrase"; ffmpeg -v error -i "$work/clip.wav" -af apad -t 9 "$@" "$out/$dest"; }
encode scope/Music/Racine.mp3 'Music root' -c:a libmp3lame
encode scope/Music/Album/Album.mp3 'Music subfolder' -c:a libmp3lame
encode scope/Download/Externe.mp3 'Outside music' -c:a libmp3lame
for i in 1 2 3 4; do say "$i" "Marker $i, M P three"; done
ffmpeg -v error -i "$work/1.wav" -i "$work/2.wav" -i "$work/3.wav" -i "$work/4.wav" \
  -f lavfi -i 'sine=frequency=310:sample_rate=22050:duration=40' \
  -filter_complex '[0:a]adelay=1000:all=1[a];[1:a]adelay=11000:all=1[b];[2:a]adelay=21000:all=1[c];[3:a]adelay=31000:all=1[d];[4:a]volume=0.25[t];[t][a][b][c][d]amix=inputs=5:duration=first:normalize=0' \
  -c:a libmp3lame "$out/formats/Piste-MP3.mp3"
encode formats/Piste-M4A.m4a 'M four A, red river' -c:a aac -profile:a aac_low
encode formats/Piste-FLAC.flac 'Flac, blue mountain' -c:a flac
encode formats/Piste-Vorbis.ogg 'Vorbis, amber forest' -c:a libvorbis
encode formats/Piste-Opus.opus 'Opus, golden valley' -c:a libopus
encode formats/Piste-WAV.wav 'Wave, emerald lake' -c:a pcm_s16le
encode formats/Piste-AAC.mp4 'A A C, silver bridge' -c:a aac -profile:a aac_low
video() {
  local name=$1 color=$2 label=$3; shift 3
  say clip "$label video, spoken audio only"
  ffmpeg -v error -f lavfi -i "color=$color:s=320x240:r=24:d=9" -i "$work/clip.wav" \
    -vf "drawtext=font=DejaVu Sans:text=$label:fontcolor=white:fontsize=34:x=30+10*t:y=100" -af apad -t 9 "$@" "$out/formats/$name"
}
video Clip-MP4.mp4 red 'MP4' -c:v libx264 -pix_fmt yuv420p -c:a aac -profile:a aac_low
video Clip-Ogg.ogv blue 'OGG' -c:v libtheora -c:a libvorbis
for title in A B C D; do
  say start "Start of track $title"
  say end "End of track $title"
  ffmpeg -v error -i "$work/start.wav" -i "$work/end.wav" -f lavfi -i 'sine=frequency=270:sample_rate=22050:duration=28' \
    -filter_complex '[1:a]adelay=24000:all=1[e];[2:a]volume=0.18[t];[t][0:a][e]amix=inputs=3:duration=first:normalize=0' \
    -c:a libmp3lame "$out/queue/$title.mp3"
done
while IFS= read -r -d '' file; do
  printf '\n%s\n' "${file#"$out/"}"
  ffprobe -v error -show_entries stream=codec_type,codec_name,profile:format=duration -of compact "$file"
  ffmpeg -v error -xerror -i "$file" -f null -
done < <(find "$out" -type f -print0 | sort -z)
