# Synthetic F05 development-acceptance audio

These are local sine-wave fixtures generated with FFmpeg; they contain no copyrighted music, speech or external assets. They are packaged only in the Android test APK, never the production APK. `01-depart.mp3` carries the original purple cover and Alice Martin metadata for the seven-profile UI test. The F05 fixture mapping in `MusicSteps` installs the files under public test folders such as `Audiobooks/Atlas/`.

Approximate durations are 40, 50, 60, 30 and 20 seconds, respectively; development acceptance verifies the actual decoded duration within a small container tolerance. Frequencies are distinct so manual playback can identify each track. The fixture set has enough total audio to test a 2× speed for 60 real seconds.

Recreate the same class of fixtures with `ffmpeg` sine sources at 16 kHz, 24–32 kb/s MP3/AAC, a small original-color PNG attached to the first MP3, and title/artist metadata. Keep filenames, track order and approximate duration unchanged because generated Gherkin references those fixtures.
