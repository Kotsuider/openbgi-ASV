# OpenBGI ASV {VERSION} for Windows

Extract the ZIP into a writable folder and run OpenBGI.exe. Its built-in
launcher lets you select a game. Supply the game files separately.
OpenBGI-Launcher.cmd opens the launcher explicitly. Engine settings are
stored in openbgi.json. The distribution includes fallback Japanese fonts.

The core is upstream OpenBGI 1.0 with the fork's Cyrillic layout, text spacing,
1.685 compatibility and explicit opcode fallback. --enable=FAMILY:OP can
select the nearest registered handler when none covers the chosen profile;
the substitution is logged. Use this only for a known compatibility need.

Font size, width and letter spacing can be given as --font-size=N,
--font-width=N and --letter-spacing=N. The Android-specific font discovery,
UIF presets and custom configuration editor are features of the Android app.

This Windows package uses DirectShow for movies (--movies=player). It does
not include FFmpeg; available movie codecs depend on the installed Windows
codecs. Vorbis audio decoding is built in.

OpenBGI is GPL-2.0-only (LICENSE); stb_vorbis uses the MIT option
(LICENSE-stb_vorbis.txt). The built-in BIZ UD fonts use SIL OFL 1.1
(OFL-BIZUDGothic.txt and OFL-BIZUDMincho.txt). See NOTICES and RELEASE-NOTES.md.
Corresponding source and build instructions accompany the release.
