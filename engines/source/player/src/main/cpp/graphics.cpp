#include "graphics.h"

#include <GLES3/gl3.h>

#include <algorithm>

namespace {

EGLDisplay display = EGL_NO_DISPLAY;
EGLConfig config = nullptr;
EGLContext context = EGL_NO_CONTEXT;
EGLSurface nowhere = EGL_NO_SURFACE; // Something has to be current while there's no window.
EGLSurface screen = EGL_NO_SURFACE;
GLuint buffer = 0, colors = 0, depth = 0;
unsigned fullWidth = 0, fullHeight = 0;

std::string failed(const char* what) {
    return std::string("the graphics chip refused: ") + what + " " + std::to_string(eglGetError());
}

void drop() {
    if (buffer) glDeleteFramebuffers(1, &buffer);
    if (colors) glDeleteTextures(1, &colors);
    if (depth) glDeleteRenderbuffers(1, &depth);
    buffer = colors = depth = 0;
    fullWidth = fullHeight = 0;
}

} // namespace

std::string Graphics::open(unsigned width, unsigned height) {
    close();
    display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (display == EGL_NO_DISPLAY || !eglInitialize(display, nullptr, nullptr)) return failed("display");
    const EGLint wanted[] = {EGL_SURFACE_TYPE, EGL_WINDOW_BIT | EGL_PBUFFER_BIT, EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT,
                             EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_NONE};
    const EGLint offscreen[] = {EGL_SURFACE_TYPE, EGL_PBUFFER_BIT, EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_NONE};
    EGLint count = 0;
    if ((!eglChooseConfig(display, wanted, &config, 1, &count) || !count) && (!eglChooseConfig(display, offscreen, &config, 1, &count) || !count)) return failed("format");
    eglBindAPI(EGL_OPENGL_ES_API);
    for (EGLint minor : {2, 1, 0}) {
        const EGLint version[] = {EGL_CONTEXT_MAJOR_VERSION, 3, EGL_CONTEXT_MINOR_VERSION, minor, EGL_NONE};
        context = eglCreateContext(display, config, EGL_NO_CONTEXT, version);
        if (context != EGL_NO_CONTEXT) break;
    }
    if (context == EGL_NO_CONTEXT) return failed("OpenGL ES 3");
    const EGLint dot[] = {EGL_WIDTH, 1, EGL_HEIGHT, 1, EGL_NONE};
    nowhere = eglCreatePbufferSurface(display, config, dot);
    if (nowhere == EGL_NO_SURFACE || !eglMakeCurrent(display, nowhere, nowhere, context)) return failed("surface");
    resize(width, height);
    if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) return failed("picture");
    return "";
}

void Graphics::close() {
    if (display == EGL_NO_DISPLAY) return;
    if (context != EGL_NO_CONTEXT) drop();
    eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    if (screen != EGL_NO_SURFACE) eglDestroySurface(display, screen);
    if (nowhere != EGL_NO_SURFACE) eglDestroySurface(display, nowhere);
    if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context);
    screen = nowhere = EGL_NO_SURFACE;
    context = EGL_NO_CONTEXT;
    display = EGL_NO_DISPLAY; // Not eglTerminate: on a phone the rest of the app draws with the same one.
}

void Graphics::resize(unsigned width, unsigned height) {
    if (context == EGL_NO_CONTEXT || (width <= fullWidth && height <= fullHeight)) return;
    width = std::max(width, fullWidth);
    height = std::max(height, fullHeight);
    drop();
    fullWidth = width;
    fullHeight = height;
    glGenTextures(1, &colors);
    glBindTexture(GL_TEXTURE_2D, colors);
    glTexStorage2D(GL_TEXTURE_2D, 1, GL_RGBA8, GLsizei(width), GLsizei(height));
    glBindTexture(GL_TEXTURE_2D, 0);
    glGenRenderbuffers(1, &depth);
    glBindRenderbuffer(GL_RENDERBUFFER, depth);
    glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, GLsizei(width), GLsizei(height));
    glBindRenderbuffer(GL_RENDERBUFFER, 0);
    glGenFramebuffers(1, &buffer);
    glBindFramebuffer(GL_FRAMEBUFFER, buffer);
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colors, 0);
    glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, depth);
    glClearColor(0, 0, 0, 1);
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT);
}

uintptr_t Graphics::framebuffer() { return buffer; }

void Graphics::setWindow(EGLNativeWindowType window) {
    if (context == EGL_NO_CONTEXT) return;
    eglMakeCurrent(display, nowhere, nowhere, context);
    if (screen != EGL_NO_SURFACE) eglDestroySurface(display, screen);
    screen = EGL_NO_SURFACE;
    if (!window) return;
    screen = eglCreateWindowSurface(display, config, window, nullptr);
    if (screen == EGL_NO_SURFACE) return;
    if (!eglMakeCurrent(display, screen, screen, context)) {
        eglMakeCurrent(display, nowhere, nowhere, context);
        return;
    }
    eglSwapInterval(display, 0); // The sound sets the pace.
}

void Graphics::show(unsigned width, unsigned height) {
    if (screen == EGL_NO_SURFACE || !buffer) return;
    EGLint toWidth = 0, toHeight = 0;
    eglQuerySurface(display, screen, EGL_WIDTH, &toWidth);
    eglQuerySurface(display, screen, EGL_HEIGHT, &toHeight);
    // The engine finds everything as it left it, except for what it sets before every picture anyway.
    GLboolean scissor = glIsEnabled(GL_SCISSOR_TEST);
    glDisable(GL_SCISSOR_TEST);
    glBindFramebuffer(GL_READ_FRAMEBUFFER, buffer);
    glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
    glBlitFramebuffer(0, 0, GLint(width), GLint(height), 0, 0, toWidth, toHeight, GL_COLOR_BUFFER_BIT, GL_LINEAR);
    eglSwapBuffers(display, screen);
    glBindFramebuffer(GL_FRAMEBUFFER, buffer);
    if (scissor) glEnable(GL_SCISSOR_TEST);
}

std::vector<uint32_t> Graphics::read(unsigned width, unsigned height) {
    std::vector<uint32_t> upside(size_t(width) * height), result(upside.size());
    if (!buffer) return result;
    glBindFramebuffer(GL_FRAMEBUFFER, buffer);
    glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);
    glPixelStorei(GL_PACK_ALIGNMENT, 4);
    glReadPixels(0, 0, GLsizei(width), GLsizei(height), GL_RGBA, GL_UNSIGNED_BYTE, upside.data());
    for (unsigned y = 0; y < height; y++) std::copy_n(upside.begin() + size_t(height - 1 - y) * width, width, result.begin() + size_t(y) * width);
    for (auto& pixel : result) pixel |= 0xFF000000u;
    return result;
}
