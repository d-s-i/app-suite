#!/usr/bin/env bash
# Generate original public-storage fixtures; no APK or test-provider assets are used.
set -euo pipefail
out=${1:?an empty output directory is required}
mkdir -p "$out"
[[ -z $(ls -A "$out") ]] || { echo 'Output directory must be empty' >&2; exit 1; }
mkdir -p "$out/Récit/subfolder"
cover=$(mktemp -d)
trap 'rm -rf -- "$cover"' EXIT
ffmpeg -v error -f lavfi -i color=c=0x6138dd:s=32x32 -vf 'drawbox=x=6:y=7:w=20:h=18:color=white:t=2' -frames:v 1 -threads 1 "$cover/cover.png"
printf '%s\n' ';FFMETADATA1' '[CHAPTER]' 'TIMEBASE=1/1000' 'START=0' 'END=2400000' 'title=Start' '[CHAPTER]' 'TIMEBASE=1/1000' 'START=2400000' 'END=4800000' 'title=Middle' '[CHAPTER]' 'TIMEBASE=1/1000' 'START=4800000' 'END=7200000' 'title=End' > "$cover/chapters"
ffmpeg -v error -f lavfi -i sine=frequency=430:sample_rate=16000:duration=2400 \
  -f lavfi -i sine=frequency=560:sample_rate=16000:duration=2400 -f lavfi -i sine=frequency=670:sample_rate=16000:duration=2400 \
  -i "$cover/cover.png" -f ffmetadata -i "$cover/chapters" -filter_complex '[0:a][1:a][2:a]concat=n=3:v=0:a=1[a]' \
  -map '[a]' -map 3:v -map_chapters 4 -c:a libmp3lame -b:a 8k -c:v copy -id3v2_version 3 \
  -metadata title=Atlas -metadata artist='Alice Martin' "$out/Atlas.mp3"
tone() { ffmpeg -v error -f lavfi -i "sine=frequency=$2:sample_rate=16000:duration=$3" -c:a "$4" -b:a "$5" "$out/$1"; }
tone Voyage.m4a 710 300 aac 24k
tone Récit/01.mp3 255 65 libmp3lame 8k
tone Récit/02.m4a 345 65 aac 24k
tone Récit/03.mp3 395 65 libmp3lame 8k
tone Récit/subfolder/04.mp3 500 65 libmp3lame 8k
printf 'Not an audio track.\n' > "$out/Récit/cover.txt"
for f in "$out/Atlas.mp3" "$out/Voyage.m4a" "$out"/Récit/*.{mp3,m4a} "$out/Récit/subfolder/04.mp3"; do
  printf '\n%s\n' "${f#"$out/"}"
  ffprobe -v error -show_entries format=duration:format_tags=title,artist:chapter=start_time,end_time:chapter_tags=title:stream=codec_name:stream_disposition=attached_pic -of compact "$f"
done
