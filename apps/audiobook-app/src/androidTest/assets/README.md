# Synthetic development-acceptance audio (not external QA evidence)

These files are locally generated tones (FFmpeg sine sources), not copied music or third-party narration. They are safe to ship *as test assets only*; they are not packaged into the production APK. `Atlas.mp3` lasts exactly 02:00:00 with title/artist, an attached PNG cover and three embedded ID3 chapters Start/Middle/End at 0/40/80 minutes (three distinct pitches). `Voyage.m4a` lasts 05:00 and has no title/artist/cover/chapters. `Récit` contains three direct 65-second tracks with distinct pitches plus a text file and one nested track, both of which must be ignored.

Reproduce with FFmpeg using `sine=frequency=F:sample_rate=16000:duration=D`, 8 kb/s `libmp3lame` or 24 kb/s AAC as appropriate; combine the three 2400-second Atlas segments (440, 554, 659 Hz) with the `concat` filter, an original 32×32 purple PNG cover, `atlas-chapters.ffmeta` (`-map_chapters`), ID3v2.3 and `-metadata title=Atlas -metadata artist='Alice Martin'`. Voyage uses 698 Hz; folder tracks use 262, 330, 392 Hz. Keep durations, metadata, chapter boundaries and hashes under review if regenerating: the Gherkin scenario IDs and assertions are not changed to fit a fixture.

SHA-256:
- `Atlas.mp3`: `a7d8e8ba4a316ac61bbdc3289fd526a78727b6caa7d9de0206a4b2e5433e3e12`
- `Voyage.m4a`: `df4c4f009991577175f08ebe39ccb03d24709153da186891561186da02e4ddfd`
- `Récit/01.mp3`: `7cf1c2fdb0a4883b83734b8c9ac0acb9700fba4d086b5e57ad05276994a43a6b`
- `Récit/02.m4a`: `b51263bf7d960e4909fabfa792d0778f0c2b6078c44f30b508eecdab13c1082f`
- `Récit/03.mp3`: `8f498291021dcceb32857afdef2f53cc15bd0798f577162d2843c1a8bb96b5ae`

These development fixtures establish known inputs only. The external QA procedure still requires independent verification on an approved dedicated test device through its public UI.
