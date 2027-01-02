// Connects a Session to an Android surface, speaker and the Kotlin side in NativeEngine.kt.
#include <aaudio/AAudio.h>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <jni.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <condition_variable>
#include <deque>
#include <functional>
#include <future>
#include <mutex>
#include <thread>

#include "graphics.h"
#include "session.h"

namespace {

using Clock = std::chrono::steady_clock;

class Speaker {
public:
    ~Speaker() { stop(); }

    /** Waits until the samples fit. Returns false if there's no working speaker to keep the pace. */
    bool play(const int16_t* samples, size_t frames, double rate) {
        if (!stream && !start(rate)) return false;
        aaudio_result_t done = AAudioStream_write(stream, samples, int32_t(frames), 200'000'000);
        if (done >= 0) return true;
        stop(); // Happens when headphones are plugged in or out. The next call opens the new device.
        return false;
    }

    void stop() {
        if (stream) AAudioStream_close(stream);
        stream = nullptr;
    }

private:
    AAudioStream* stream = nullptr;

    bool start(double rate) {
        AAudioStreamBuilder* builder = nullptr;
        if (AAudio_createStreamBuilder(&builder) != AAUDIO_OK) return false;
        AAudioStreamBuilder_setFormat(builder, AAUDIO_FORMAT_PCM_I16);
        AAudioStreamBuilder_setChannelCount(builder, 2);
        AAudioStreamBuilder_setSampleRate(builder, int32_t(rate + 0.5));
        AAudioStreamBuilder_setPerformanceMode(builder, AAUDIO_PERFORMANCE_MODE_LOW_LATENCY);
        AAudioStreamBuilder_setUsage(builder, AAUDIO_USAGE_GAME);
        aaudio_result_t result = AAudioStreamBuilder_openStream(builder, &stream);
        AAudioStreamBuilder_delete(builder);
        if (result == AAUDIO_OK) {
            // Sound comes one picture at a time, so less than about three of them would stutter.
            int32_t burst = AAudioStream_getFramesPerBurst(stream);
            AAudioStream_setBufferSizeInFrames(stream, std::max(int32_t(rate * 0.05), burst * 2));
            result = AAudioStream_requestStart(stream);
        }
        if (result == AAUDIO_OK) return true;
        __android_log_print(ANDROID_LOG_WARN, "JoyRide", "No sound: %s", AAudio_convertResultToText(result));
        stop();
        return false;
    }
};

/** Has one thread for everything that an engine does, from opening to closing. See Session. */
class Player : public Output {
public:
    Player() : thread([this] { loop(); }) {}

    /** Does something on the engine's thread, between two pictures, and waits for it. */
    template <typename Work>
    auto visit(Work work) {
        std::packaged_task<decltype(work())()> task(work);
        auto result = task.get_future();
        {
            std::lock_guard<std::mutex> lock(waiting);
            tasks.emplace_back([&task] { task(); });
        }
        wake.notify_all();
        return result.get();
    }

    void start() { change([this] { playing = true; }); }
    void stop() { change([this] { playing = false; }); }
    void setPaused(bool value) { change([&] { paused = value; }); }
    void setFast(bool value) { fast = value; }

    /** From here on, only for visitors and the engine. */
    void setWindow(ANativeWindow* next) {
        if (Session::usesGraphics()) Graphics::setWindow(next);
        if (window) ANativeWindow_release(window);
        window = next;
        shownWidth = shownHeight = 0;
        // So that a paused game isn't black after coming back to the app.
        if (Session::usesGraphics()) Graphics::show(pictureWidth, pictureHeight); else draw();
    }

    void forget() {
        picture.clear();
        pictureWidth = pictureHeight = 0;
        skipped = 0;
    }

    void video(const uint32_t* pixels, unsigned width, unsigned height) override {
        if (fast && ++skipped % FAST_SPEED) return; // The screen couldn't show them all anyway.
        picture.assign(pixels, pixels + size_t(width) * height);
        pictureWidth = width;
        pictureHeight = height;
        draw();
    }

    void drawn(unsigned width, unsigned height) override {
        pictureWidth = width;
        pictureHeight = height;
        if (fast && ++skipped % FAST_SPEED) return;
        Graphics::show(width, height);
    }

    void audio(const int16_t* samples, size_t frames) override {
        if (!fast && speaker.play(samples, frames, Session::sampleRate())) paced = true;
    }

private:
    static constexpr int FAST_SPEED = 4;

    std::mutex waiting;
    std::condition_variable wake;
    std::deque<std::function<void()>> tasks; // These three are guarded by waiting.
    bool playing = false, paused = false;
    std::atomic<bool> fast{false};

    // Everything below belongs to the thread.
    bool paced = false; // Whether the speaker set the pace for this picture.
    unsigned skipped = 0;
    Speaker speaker;
    ANativeWindow* window = nullptr;
    std::vector<uint32_t> picture;
    unsigned pictureWidth = 0, pictureHeight = 0, shownWidth = 0, shownHeight = 0, zoom = 1;
    std::thread thread; // Last, because it uses all of these.

    template <typename Change>
    void change(Change what) {
        {
            std::lock_guard<std::mutex> lock(waiting);
            what();
        }
        wake.notify_all();
    }

    void loop() {
        auto next = Clock::now();
        while (true) {
            {
                std::unique_lock<std::mutex> lock(waiting);
                if (!playing || paused) {
                    if (tasks.empty()) {
                        speaker.stop(); // Or it would repeat what it has, and keep the phone awake.
                        wake.wait(lock, [this] { return !tasks.empty() || (playing && !paused); });
                    }
                    next = Clock::now();
                }
                while (!tasks.empty()) {
                    auto task = std::move(tasks.front());
                    tasks.pop_front();
                    lock.unlock();
                    task();
                    lock.lock();
                }
                if (!playing || paused) continue;
            }
            paced = false;
            Session::run();
            std::chrono::duration<double> length(1 / Session::framesPerSecond() / (fast ? FAST_SPEED : 1));
            auto now = Clock::now();
            if (paced) {
                next = now;
                continue;
            }
            next += std::chrono::duration_cast<Clock::duration>(length);
            if (next < now - std::chrono::milliseconds(100)) next = now; // Too slow to keep up: don't rush afterwards.
            std::this_thread::sleep_until(next);
        }
    }

    void draw() {
        if (!window || picture.empty()) return;
        // Whole-number enlarging keeps pixels crisp; the phone stretches the rest of the way.
        // Decided once per window, because its height changes with the size we ask for below.
        if (!shownWidth) zoom = std::clamp(ANativeWindow_getHeight(window) / int(pictureHeight), 1, 4);
        unsigned width = pictureWidth * zoom, height = pictureHeight * zoom;
        if (width != shownWidth || height != shownHeight) {
            ANativeWindow_setBuffersGeometry(window, int(width), int(height), WINDOW_FORMAT_RGBX_8888);
            shownWidth = width;
            shownHeight = height;
        }
        ANativeWindow_Buffer buffer;
        if (ANativeWindow_lock(window, &buffer, nullptr) != 0) return;
        unsigned columns = std::min(pictureWidth, unsigned(buffer.width) / zoom), rows = std::min(pictureHeight, unsigned(buffer.height) / zoom);
        auto bits = static_cast<uint32_t*>(buffer.bits);
        for (unsigned y = 0; y < rows; y++) {
            const uint32_t* from = picture.data() + size_t(y) * pictureWidth;
            uint32_t* line = bits + size_t(y) * zoom * buffer.stride;
            uint32_t* to = line;
            for (unsigned x = 0; x < columns; x++, to += zoom) std::fill_n(to, zoom, from[x]);
            for (unsigned copy = 1; copy < zoom; copy++) std::copy_n(line, columns * zoom, line + size_t(copy) * buffer.stride);
        }
        ANativeWindow_unlockAndPost(window);
    }
};

Player& player = *new Player; // Never ends, so that its thread doesn't either.

std::string text(JNIEnv* env, jstring value) {
    const char* chars = env->GetStringUTFChars(value, nullptr);
    std::string result = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(value, chars);
    return result;
}

std::vector<uint8_t> bytes(JNIEnv* env, jbyteArray value) {
    std::vector<uint8_t> result(size_t(env->GetArrayLength(value)));
    env->GetByteArrayRegion(value, 0, jsize(result.size()), reinterpret_cast<jbyte*>(result.data()));
    return result;
}

/** Null for nothing, or if there isn't enough memory, which leaves an exception for Kotlin. */
jbyteArray array(JNIEnv* env, const std::vector<uint8_t>& value) {
    if (value.empty()) return nullptr;
    jbyteArray result = env->NewByteArray(jsize(value.size()));
    if (result) env->SetByteArrayRegion(result, 0, jsize(value.size()), reinterpret_cast<const jbyte*>(value.data()));
    return result;
}

} // namespace

#define NATIVE(type, name) extern "C" JNIEXPORT type JNICALL Java_dev_phonegaminghub_play_NativeEngine_##name

NATIVE(jstring, open)(JNIEnv* env, jobject, jstring core, jstring systemDir, jstring saveDir, jobjectArray names, jintArray descriptors) {
    std::vector<Files::File> files(size_t(env->GetArrayLength(names)));
    std::vector<jint> opened(files.size());
    env->GetIntArrayRegion(descriptors, 0, jsize(opened.size()), opened.data());
    for (size_t i = 0; i < files.size(); i++) {
        auto name = static_cast<jstring>(env->GetObjectArrayElement(names, jsize(i)));
        files[i] = {text(env, name), opened[i]};
        env->DeleteLocalRef(name);
    }
    std::string path = text(env, core), system = text(env, systemDir), saves = text(env, saveDir);
    std::string error = player.visit([&] {
        player.forget();
        return Session::open(path, system, saves, &player, std::move(files));
    });
    return error.empty() ? nullptr : env->NewStringUTF(error.c_str());
}

NATIVE(void, setOption)(JNIEnv* env, jobject, jstring name, jstring value) {
    std::string key = text(env, name), setting = text(env, value);
    player.visit([&] { Session::setOption(key, setting); });
}

NATIVE(jboolean, load)(JNIEnv* env, jobject, jstring name, jbyteArray game, jint controller, jint disc, jstring discName) {
    std::string path = text(env, name), first = text(env, discName);
    std::vector<uint8_t> data = bytes(env, game);
    return player.visit([&] {
        Session::setController(unsigned(controller));
        return Session::load(path, std::move(data), unsigned(disc), first);
    });
}

NATIVE(void, start)(JNIEnv*, jobject) { player.start(); }

NATIVE(void, close)(JNIEnv*, jobject) {
    player.stop();
    player.visit([] { Session::close(); });
}

NATIVE(void, setSticks)(JNIEnv*, jobject, jint leftX, jint leftY, jint rightX, jint rightY) {
    Session::setSticks(leftX, leftY, rightX, rightY);
}

NATIVE(jint, rumble)(JNIEnv*, jobject) { return jint(Session::rumble()); } // Asked often, so without waiting for the game.

NATIVE(jint, discs)(JNIEnv*, jobject) {
    return player.visit([] { return jint(Session::discs()); });
}

NATIVE(jint, disc)(JNIEnv*, jobject) {
    return player.visit([] { return jint(Session::disc()); });
}

NATIVE(jboolean, setDisc)(JNIEnv*, jobject, jint index) {
    return player.visit([&] { return Session::setDisc(unsigned(index)); });
}

NATIVE(void, setPaused)(JNIEnv*, jobject, jboolean paused) { player.setPaused(paused); }

NATIVE(void, setFast)(JNIEnv*, jobject, jboolean fast) { player.setFast(fast); }

NATIVE(void, setButtons)(JNIEnv*, jobject, jint buttons) { Session::setButtons(uint32_t(buttons)); }

/** Waits, because Android takes the surface away as soon as this returns. */
NATIVE(void, setSurface)(JNIEnv* env, jobject, jobject surface) {
    ANativeWindow* window = surface ? ANativeWindow_fromSurface(env, surface) : nullptr;
    player.visit([&] { player.setWindow(window); });
}

NATIVE(jfloat, aspectRatio)(JNIEnv*, jobject) { return Session::aspectRatio(); } // Likewise

NATIVE(void, reset)(JNIEnv*, jobject) {
    player.visit([] { Session::reset(); });
}

NATIVE(jbyteArray, battery)(JNIEnv* env, jobject) {
    return array(env, player.visit([] { return Session::battery(); }));
}

NATIVE(void, setBattery)(JNIEnv* env, jobject, jbyteArray data) {
    std::vector<uint8_t> saved = bytes(env, data);
    player.visit([&] { Session::setBattery(saved); });
}

NATIVE(jbyteArray, state)(JNIEnv* env, jobject) {
    return array(env, player.visit([] { return Session::state(); }));
}

NATIVE(jboolean, setState)(JNIEnv* env, jobject, jbyteArray data) {
    std::vector<uint8_t> saved = bytes(env, data);
    return player.visit([&] { return Session::setState(saved); });
}
