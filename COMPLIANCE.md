# Licensing and compliance

| Component | Licence | How it enters the build |
|---|---|---|
| This app | GPL-3.0-or-later | this repository |
| FujiNet Go Channel F Desktop's core (session, input, cartridge) | GPL-3.0-or-later | fetched at a fixed version by `tools/core/stage-core.sh` |
| The console, its picture and its sound, transposed to C from MAME's Channel F | GPL-2.0-or-later; © Juergen Buchmueller, Frank Palazzolo, Sean Riddle | part of the desktop's core, notices kept in each file |
| The F8 processor and the Videocarts, transposed from MAME | BSD-3-Clause; © Juergen Buchmueller, Fabio Priuli | the same |
| The stand-in BIOS | GPL-3.0-or-later | the desktop project's own, written from a description of what the real one does |
| FujiNet firmware, and its Channel F cartridge and CONFIG client | GPL-3.0-or-later | the cartridge's sources are staged by `tools/core/stage-core.sh`; `libfujinet.so` is built by `tools/fujinet/build-fujinet.sh` |
| Mbed TLS | Apache-2.0 or GPL-2.0-or-later | built with the firmware |
| Oboe, AndroidX, Jetpack Compose, Kotlin | Apache-2.0 | Gradle |

The combined work is distributed under **GPL-3.0**. This repository, with the
sources its scripts fetch, is the corresponding source.

## Changes to other people's code

- The desktop core: `tools/core/patches/`, one file for each purpose.
- FujiNet firmware: `tools/fujinet/build-fujinet.sh` and `tools/fujinet/patches/`
  hold every change (a shared library, an entry point the app calls, Android's
  paths, and Mbed TLS).

## ROMs

The console's BIOS and the Videocarts are copyrighted. None is in the app or in this
repository, and none is fetched. The user imports or opens their own files on the
device, or boots them from a FujiNet host they choose. The Channel F programs in the
app are FujiNet's own CONFIG client and the stand-in BIOS.

`tools/release-play.sh` looks for the BIOS and cartridges in every file of a release before it
passes.
