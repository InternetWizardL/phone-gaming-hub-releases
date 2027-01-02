// Where an engine draws that uses the graphics chip. Works on a phone, and on a computer without a screen for tests.
// Graphics chips tie everything to one thread, so all of this has to be called from the same one.
#pragma once

#include <EGL/egl.h>

#include <cstdint>
#include <string>
#include <vector>

class Graphics {
public:
    /** Returns an empty string, or what went wrong. The engine's pictures can be up to this large. */
    static std::string open(unsigned width, unsigned height);
    static void close();

    /** Makes room for larger pictures. */
    static void resize(unsigned width, unsigned height);

    /** What the engine has to draw into. */
    static uintptr_t framebuffer();

    /** Where to show it, or nowhere. */
    static void setWindow(EGLNativeWindowType window);

    /** Puts a picture of this size on the window, over all of it. */
    static void show(unsigned width, unsigned height);

    /** The same as in Output::video. */
    static std::vector<uint32_t> read(unsigned width, unsigned height);
};
