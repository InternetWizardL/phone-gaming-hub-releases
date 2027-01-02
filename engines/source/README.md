# JoyRide Engines 1.4.2

The complete source of the app that plays PlayStation, Nintendo 64 and NES games for JoyRide. It's free software under the
[GNU General Public License, version 3](LICENSE) or later. Its engine for Nintendo 64 is under [version 2](engines/LICENSE-GPL-2).
[Credits](engines/NOTICES.md)

To build it with JDK 21 and the Android SDK:

    ./gradlew :engines:assembleRelease

That downloads the engines' own source, [PCSX ReARMed](https://github.com/libretro/pcsx_rearmed),
[Mupen64Plus-Next](https://github.com/libretro/mupen64plus-libretro-nx) and [FCEUmm](https://github.com/libretro/libretro-fceumm), in exactly the versions that engines/src/main/cpp/engines.cmake names.

JoyRide only starts a copy with JoyRide's own signature. To use one that you changed, start `dev.phonegaminghub.engines/.PlayActivity`
from an app of yours with the same signature, with the extras that `PlayModel.intent` in player sets.
