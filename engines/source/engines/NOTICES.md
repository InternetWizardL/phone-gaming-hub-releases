# JoyRide Engines

Plays PlayStation, Nintendo 64 and NES games for JoyRide. Copyright the makers of JoyRide and of the engines below.

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published
by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. It comes without any warranty,
without even the implied warranty of merchantability or fitness for a particular purpose.

The license: https://www.gnu.org/licenses/gpl-3.0.html

What the makers of JoyRide wrote in it can also be used under version 2. The engine for Nintendo 64 is a program of its own, in a library
of its own that is loaded for those games only, and is under version 2: https://www.gnu.org/licenses/old-licenses/gpl-2.0.html

The complete source: https://github.com/InternetWizardL/phone-gaming-hub-releases/tree/main/engines/source

It contains no games and no BIOS files.

## PCSX ReARMed

Plays PlayStation games. By Grazvydas Ignotas (notaz), and based on PCSX-Reloaded, PCSX-df and PCSX by their teams, with work by Ari64,
Exophase, Una-i, senquack and many others. Under the GNU GPL, version 2 or later. It's unchanged. This is the exact source it's built from:
https://github.com/libretro/pcsx_rearmed/tree/e18c57469424764a191275868fa292da5899cb42

It includes libchdr (BSD 3-Clause, copyright Romain Tisserand and Aaron Giles), LZMA SDK (public domain, by Igor Pavlov), Zstandard (BSD 3-Clause, copyright
Meta Platforms, Inc. and affiliates) and libretro-common (MIT, copyright the RetroArch team). Their license texts are in that source, under deps.

## Mupen64Plus-Next

Plays Nintendo 64 games. By m4xw, the libretro team, and many others, from these programs, all under the GNU GPL, version 2, and most of them
also under any later version:

- Mupen64Plus and its high-level emulation of the RSP, by Richard Goedeken, Bobby Smiles and others, based on Mupen64 by Hacktarux, and its
  translator for the processor, by Ari64, Gillou68310 and others
- GLideN64, by Sergey Lipskiy, which draws. It's based on glN64 by Orkin, and has parts of gles2n64 by Yongzh, of z64 by ziggy, and of
  GlideHQ, copyright 2007 Hiroshi Morii

This is the exact source it's built from: https://github.com/libretro/mupen64plus-libretro-nx/tree/8623e490a8773fcb6c10f424cebbdb0ac44e88ea
No file in it was changed, but these were left out: the renderers Angrylion RDP Plus and paraLLEl-RDP, the processors cxd4 and paraLLEl-RSP, and the
xBRZ filter of GLideN64, which has a license of its own. no_xbrz.cpp takes its place.

It includes libpng (copyright Glenn Randers-Pehrson and contributors, under the libpng license), MiniZip (copyright Gilles Vollant, zlib license), xxHash
(BSD 2-Clause, copyright Yann Collet), an MD5 by L. Peter Deutsch (zlib license), and libretro-common (MIT, copyright the RetroArch team). Their
license texts are in that source. The list of games that can use a Rumble Pak is made from the one in Mupen64Plus.

## FCEUmm

Plays NES games. By CaH4e3, based on FCE Ultra by Xodnizel and FCE by Bero. Under the GNU GPL, version 2 or later. It's unchanged. This is
the exact source it's built from: https://github.com/libretro/libretro-fceumm/tree/dac51b8e48afffb0532190972b94e4a5aea7d6f1

Its NTSC filter is by Shay Green, under the GNU LGPL 2.1 or later.

## Android libraries

Jetpack Compose and the other AndroidX libraries, copyright The Android Open Source Project, and Kotlin and its coroutines, copyright JetBrains
s.r.o. and contributors, are under the Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0

## Tabler Icons

MIT License

Copyright (c) 2020-2026 Paweł Kuna

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
