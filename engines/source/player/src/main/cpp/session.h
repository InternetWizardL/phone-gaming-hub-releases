// Runs one game in one libretro core. Knows nothing about Android, so that it can be tested anywhere.
#pragma once

#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

#include "files.h"

/** Where a running game's picture and sound go. Both are called from within Session::run. */
class Output {
public:
    virtual ~Output() = default;
    /** One byte each of red, green, blue and nothing per pixel, without gaps between the rows. */
    virtual void video(const uint32_t* pixels, unsigned width, unsigned height) = 0;
    /** Instead of that, for engines that draw with the graphics chip: the picture is in Graphics. */
    virtual void drawn(unsigned width, unsigned height) = 0;
    /** Pairs of left and right samples. May wait until there is room for them, which sets the pace of the game. */
    virtual void audio(const int16_t* samples, size_t frames) = 0;
};

/**
 * Cores keep their state in globals, so there can only be one session in a process at a time.
 * Everything from open to close has to be called from the same thread: some engines switch between stacks that belong to it, and
 * graphics chips want it too. Only setButtons, setSticks and rumble can be called from anywhere.
 */
class Session {
public:
    /** Returns an empty string, or what went wrong. Games that are too large for memory come as open [files]. */
    static std::string open(const std::string& core, const std::string& systemDir, const std::string& saveDir, Output* output,
                            std::vector<Files::File> files = {});

    /** What the game can tell apart: a RETRO_DEVICE, or a kind of it that the core has a number for. */
    static void setController(unsigned device);

    /** One of the engine's own settings, in its words. Between open and load, or while the game runs. */
    static void setOption(const std::string& name, const std::string& value);

    /** Whether the engine draws with the graphics chip. */
    static bool usesGraphics();

    /** Takes the game from [game], or if that's empty, from the open file called [name]. If that lists
     *  several discs, the game can begin with another than the first: number [disc], from 0, called [discName]. */
    static bool load(const std::string& name, std::vector<uint8_t> game, unsigned disc = 0, const std::string& discName = "");
    static void close();

    /** Advances the game by one frame. */
    static void run();
    static void reset();

    /** A bit for each RETRO_DEVICE_ID_JOYPAD button that is down. */
    static void setButtons(uint32_t buttons);

    /** From -32767 to 32767, right and down being positive. */
    static void setSticks(int leftX, int leftY, int rightX, int rightY);

    /** How hard the controller's two motors should run, from 0 to 65535. The strong one is in the upper half.
        It's the most since the last call, so that a kick that lasts a single frame isn't missed. */
    static uint32_t rumble();

    /** For games that come on more than one. */
    static unsigned discs();
    static unsigned disc();
    static bool setDisc(unsigned index);

    static double framesPerSecond();
    static double sampleRate();
    /** This one can be asked from anywhere, too. */
    static float aspectRatio();

    /** What the cartridge's battery keeps: the game's own saves. */
    static std::vector<uint8_t> battery();
    static void setBattery(const std::vector<uint8_t>& data);

    /** The whole machine at this moment. Empty if the core can't do it. */
    static std::vector<uint8_t> state();
    static bool setState(const std::vector<uint8_t>& data);
};
