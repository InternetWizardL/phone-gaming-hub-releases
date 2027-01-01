# JoyRide Engines 1.2.1

The complete source of the app that plays PlayStation and NES games for JoyRide. It's free software under the
[GNU General Public License, version 3](LICENSE) or later. [Credits](engines/NOTICES.md)

To build it with JDK 21 and the Android SDK:

    ./gradlew :engines:assembleRelease

That downloads the engines' own source, [PCSX ReARMed](https://github.com/libretro/pcsx_rearmed) and
[FCEUmm](https://github.com/libretro/libretro-fceumm), in exactly the versions that engines/src/main/cpp/engines.cmake names.

JoyRide only starts a copy with JoyRide's own signature. To use one that you changed, start `dev.phonegaminghub.engines/.PlayActivity`
from an app of yours with the same signature, with the extras that `PlayModel.intent` in player sets.
