#include "session.h"

#include <algorithm>
#include <atomic>
#include <cstdarg>
#include <cstdio>
#include <cstring>
#include <dlfcn.h>
#include <map>
#include <utility>

#include "graphics.h"
#include "libretro.h"

namespace {

struct Core {
    void* library = nullptr;
    void (*init)() = nullptr;
    void (*deinit)() = nullptr;
    void (*set_environment)(retro_environment_t) = nullptr;
    void (*set_video_refresh)(retro_video_refresh_t) = nullptr;
    void (*set_audio_sample)(retro_audio_sample_t) = nullptr;
    void (*set_audio_sample_batch)(retro_audio_sample_batch_t) = nullptr;
    void (*set_input_poll)(retro_input_poll_t) = nullptr;
    void (*set_input_state)(retro_input_state_t) = nullptr;
    void (*set_controller_port_device)(unsigned, unsigned) = nullptr;
    void (*get_system_info)(retro_system_info*) = nullptr;
    void (*get_system_av_info)(retro_system_av_info*) = nullptr;
    bool (*load_game)(const retro_game_info*) = nullptr;
    void (*unload_game)() = nullptr;
    void (*run)() = nullptr;
    void (*reset)() = nullptr;
    size_t (*serialize_size)() = nullptr;
    bool (*serialize)(void*, size_t) = nullptr;
    bool (*unserialize)(const void*, size_t) = nullptr;
    void* (*get_memory_data)(unsigned) = nullptr;
    size_t (*get_memory_size)(unsigned) = nullptr;
};

Core core;
Output* output = nullptr;
std::string systemDirectory;
std::string saveDirectory;
std::vector<uint8_t> game; // Cores may go on reading the game from here while it runs.
bool loaded = false;

// The game's name in the parts that some engines ask for, because they would otherwise open the file themselves.
std::string gamePath, gameName, gameEnding;
retro_game_info_ext details{};

retro_pixel_format pixelFormat = RETRO_PIXEL_FORMAT_0RGB1555;
retro_system_av_info av{};
std::atomic<float> aspect{4.0f / 3.0f}; // Read by the screen while the game changes it.
std::atomic<uint32_t> buttons{0};
std::atomic<uint32_t> tapped{0}; // Since the last frame, so that a press shorter than one still counts.
uint32_t thisFrame = 0;
std::atomic<int16_t> sticks[4];
std::atomic<uint16_t> motors[2]; // Strong, weak
std::atomic<uint16_t> peaks[2]; // The most since someone asked
unsigned controller = RETRO_DEVICE_JOYPAD;
std::map<std::string, std::string> options;
bool optionsChanged = false;
retro_hw_render_callback chip{}; // For engines that draw with the graphics chip
bool usesChip = false;
retro_disk_control_ext_callback drive{};
std::vector<uint32_t> picture;

void log(retro_log_level level, const char* format, ...) {
    if (level < RETRO_LOG_WARN) return;
    va_list args;
    va_start(args, format);
    vfprintf(stderr, format, args);
    va_end(args);
}

void measure() {
    const retro_game_geometry& g = av.geometry;
    if (g.aspect_ratio > 0) aspect = g.aspect_ratio;
    else if (g.base_height) aspect = float(g.base_width) / float(g.base_height);
}

/** Engines only know their own defaults from being told them back. */
void remember(const retro_core_options_v2* list) {
    if (!list || !list->definitions) return;
    for (auto option = list->definitions; option->key; option++) {
        const char* value = option->default_value ? option->default_value : option->values[0].value;
        if (value) options[option->key] = value;
    }
}

bool setMotor(unsigned port, retro_rumble_effect effect, uint16_t strength) {
    if (port != 0) return true;
    motors[effect == RETRO_RUMBLE_WEAK] = strength;
    auto& peak = peaks[effect == RETRO_RUMBLE_WEAK];
    if (strength > peak) peak = strength;
    return true;
}

bool environment(unsigned command, void* data) {
    switch (command) {
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
            pixelFormat = *static_cast<const retro_pixel_format*>(data);
            return pixelFormat == RETRO_PIXEL_FORMAT_0RGB1555 || pixelFormat == RETRO_PIXEL_FORMAT_XRGB8888 ||
                   pixelFormat == RETRO_PIXEL_FORMAT_RGB565;
        case RETRO_ENVIRONMENT_GET_CAN_DUPE:
            *static_cast<bool*>(data) = true;
            return true;
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
            *static_cast<const char**>(data) = systemDirectory.c_str();
            return true;
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
            *static_cast<const char**>(data) = saveDirectory.c_str();
            return true;
        case RETRO_ENVIRONMENT_GET_LOG_INTERFACE:
            static_cast<retro_log_callback*>(data)->log = log;
            return true;
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:
            return true;
        case RETRO_ENVIRONMENT_GET_CORE_OPTIONS_VERSION:
            *static_cast<unsigned*>(data) = 2;
            return true;
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2:
            remember(static_cast<const retro_core_options_v2*>(data));
            return true;
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2_INTL:
            remember(static_cast<const retro_core_options_v2_intl*>(data)->us);
            return true;
        case RETRO_ENVIRONMENT_GET_RUMBLE_INTERFACE:
            static_cast<retro_rumble_interface*>(data)->set_rumble_state = setMotor;
            return true;
        case RETRO_ENVIRONMENT_GET_VARIABLE: {
            auto variable = static_cast<retro_variable*>(data);
            auto found = options.find(variable->key ? variable->key : "");
            variable->value = found == options.end() ? nullptr : found->second.c_str();
            return variable->value != nullptr;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:
            *static_cast<bool*>(data) = optionsChanged;
            optionsChanged = false;
            return true;
        case RETRO_ENVIRONMENT_SET_HW_RENDER: {
            auto wanted = static_cast<retro_hw_render_callback*>(data);
            if (wanted->context_type != RETRO_HW_CONTEXT_OPENGLES3 && wanted->context_type != RETRO_HW_CONTEXT_OPENGLES_VERSION) return false;
            wanted->get_current_framebuffer = Graphics::framebuffer;
            wanted->get_proc_address = [](const char* name) { return reinterpret_cast<retro_proc_address_t>(eglGetProcAddress(name)); };
            chip = *wanted;
            usesChip = true;
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VFS_INTERFACE: {
            auto info = static_cast<retro_vfs_interface_info*>(data);
            if (!Files::any() || info->required_interface_version > 3) return false;
            info->required_interface_version = 3;
            info->iface = Files::interface();
            return true;
        }
        case RETRO_ENVIRONMENT_GET_DISK_CONTROL_INTERFACE_VERSION:
            *static_cast<unsigned*>(data) = 1;
            return true;
        case RETRO_ENVIRONMENT_SET_DISK_CONTROL_EXT_INTERFACE:
            drive = *static_cast<const retro_disk_control_ext_callback*>(data);
            return true;
        case RETRO_ENVIRONMENT_SET_CONTENT_INFO_OVERRIDE:
            return true; // Engines that can do without a file get the game from memory.
        case RETRO_ENVIRONMENT_GET_GAME_INFO_EXT:
            if (!details.data) return false;
            *static_cast<const retro_game_info_ext**>(data) = &details;
            return true;
        case RETRO_ENVIRONMENT_SET_GEOMETRY:
            av.geometry = *static_cast<const retro_game_geometry*>(data);
            measure();
            if (usesChip) Graphics::resize(av.geometry.base_width, av.geometry.base_height);
            return true;
        case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO:
            av = *static_cast<const retro_system_av_info*>(data);
            measure();
            if (usesChip) Graphics::resize(av.geometry.max_width, av.geometry.max_height);
            return true;
        default:
            return false; // Cores fall back to their defaults for anything we don't offer.
    }
}

uint32_t rgb(unsigned red, unsigned green, unsigned blue) { // In memory: red, green, blue, 255.
    return 0xFF000000u | blue << 16 | green << 8 | red;
}

void videoRefresh(const void* data, unsigned width, unsigned height, size_t pitch) {
    if (!data || !output) return; // Null means the same picture as before.
    if (data == RETRO_HW_FRAME_BUFFER_VALID) {
        output->drawn(width, height);
        return;
    }
    picture.resize(size_t(width) * height);
    uint32_t* to = picture.data();
    for (unsigned y = 0; y < height; y++) {
        const uint8_t* row = static_cast<const uint8_t*>(data) + y * pitch;
        if (pixelFormat == RETRO_PIXEL_FORMAT_XRGB8888) {
            auto from = reinterpret_cast<const uint32_t*>(row);
            for (unsigned x = 0; x < width; x++) *to++ = rgb(from[x] >> 16 & 255, from[x] >> 8 & 255, from[x] & 255);
        } else {
            auto from = reinterpret_cast<const uint16_t*>(row);
            bool is565 = pixelFormat == RETRO_PIXEL_FORMAT_RGB565;
            for (unsigned x = 0; x < width; x++) {
                unsigned p = from[x];
                unsigned red = is565 ? p >> 11 : p >> 10 & 31, blue = p & 31;
                unsigned green = is565 ? p >> 5 & 63 : (p >> 5 & 31) << 1;
                // Repeating the top bits below makes full brightness 255 rather than 248.
                *to++ = rgb(red << 3 | red >> 2, green << 2 | green >> 4, blue << 3 | blue >> 2);
            }
        }
    }
    output->video(picture.data(), width, height);
}

size_t audioBatch(const int16_t* samples, size_t frames) {
    if (output) output->audio(samples, frames);
    return frames;
}

void audioSample(int16_t left, int16_t right) {
    int16_t pair[] = {left, right};
    audioBatch(pair, 1);
}

int16_t inputState(unsigned port, unsigned device, unsigned index, unsigned id) {
    if (port == 0 && device == RETRO_DEVICE_ANALOG && index <= RETRO_DEVICE_INDEX_ANALOG_RIGHT && id <= RETRO_DEVICE_ID_ANALOG_Y) return sticks[index * 2 + id];
    if (port != 0 || device != RETRO_DEVICE_JOYPAD) return 0;
    uint32_t down = thisFrame;
    if (id == RETRO_DEVICE_ID_JOYPAD_MASK) return int16_t(down);
    return id < 16 ? down >> id & 1 : 0;
}

template <typename T>
bool find(T& function, const char* name) {
    function = reinterpret_cast<T>(dlsym(core.library, name));
    return function != nullptr;
}

} // namespace

std::string Session::open(const std::string& path, const std::string& systemDir, const std::string& saveDir, Output* to,
                          std::vector<Files::File> files) {
    close();
    Files::set(std::move(files));
    core.library = dlopen(path.c_str(), RTLD_NOW | RTLD_LOCAL);
    if (!core.library) return dlerror();
#define FIND(name) find(core.name, "retro_" #name)
    bool complete = FIND(init) && FIND(deinit) && FIND(set_environment) && FIND(set_video_refresh) && FIND(set_audio_sample) &&
        FIND(set_audio_sample_batch) && FIND(set_input_poll) && FIND(set_input_state) && FIND(set_controller_port_device) &&
        FIND(get_system_info) && FIND(get_system_av_info) && FIND(load_game) && FIND(unload_game) && FIND(run) && FIND(reset) &&
        FIND(serialize_size) && FIND(serialize) && FIND(unserialize) && FIND(get_memory_data) && FIND(get_memory_size);
#undef FIND
    if (!complete) {
        dlclose(core.library);
        core = {};
        return "not a libretro core";
    }
    systemDirectory = systemDir;
    saveDirectory = saveDir;
    output = to;
    core.set_environment(environment);
    core.set_video_refresh(videoRefresh);
    core.set_audio_sample(audioSample);
    core.set_audio_sample_batch(audioBatch);
    core.set_input_poll([] { thisFrame = tapped.exchange(0) | buttons.load(); });
    core.set_input_state(inputState);
    core.init();
    return "";
}

void Session::setController(unsigned device) { controller = device; }

void Session::setOption(const std::string& name, const std::string& value) {
    options[name] = value;
    optionsChanged = loaded;
}

bool Session::usesGraphics() { return usesChip; }

bool Session::load(const std::string& name, std::vector<uint8_t> data, unsigned disc, const std::string& discName) {
    if (!core.library) return false;
    bool fromFile = data.empty();
    std::string path = fromFile ? Files::path(name) : name;
    game = std::move(data);
    gamePath = path;
    size_t dot = path.rfind('.'), slash = path.rfind('/') + 1; // 0 without one
    gameName = path.substr(slash, dot == std::string::npos || dot < slash ? std::string::npos : dot - slash);
    gameEnding = dot == std::string::npos || dot < slash ? "" : path.substr(dot + 1);
    std::transform(gameEnding.begin(), gameEnding.end(), gameEnding.begin(), [](unsigned char c) { return char(tolower(c)); });
    details = {};
    details.full_path = gamePath.c_str();
    details.dir = saveDirectory.c_str();
    details.name = gameName.c_str();
    details.ext = gameEnding.c_str();
    details.data = fromFile ? nullptr : game.data();
    details.size = game.size();
    details.persistent_data = true;
    retro_game_info info{gamePath.c_str(), details.data, game.size(), nullptr};
    if (disc && drive.set_initial_image) drive.set_initial_image(disc, Files::path(discName).c_str());
    loaded = core.load_game(&info);
    if (!loaded) return false;
    core.get_system_av_info(&av);
    measure();
    if (usesChip) {
        std::string error = Graphics::open(std::max(av.geometry.max_width, 640u), std::max(av.geometry.max_height, 480u));
        if (!error.empty()) {
            log(RETRO_LOG_ERROR, "%s\n", error.c_str());
            usesChip = false; // So that close doesn't have the engine tidy up what it never had.
            return false;
        }
        chip.context_reset();
    }
    core.set_controller_port_device(0, controller);
    return true;
}

void Session::close() {
    if (!core.library) return;
    if (usesChip && loaded && chip.context_destroy) chip.context_destroy();
    if (loaded) core.unload_game();
    core.deinit();
    Graphics::close();
    chip = {};
    usesChip = false;
    optionsChanged = false;
    dlclose(core.library);
    core = {};
    loaded = false;
    output = nullptr;
    buttons = 0;
    tapped = 0;
    for (auto& stick : sticks) stick = 0;
    for (auto& motor : motors) motor = 0;
    for (auto& peak : peaks) peak = 0;
    controller = RETRO_DEVICE_JOYPAD;
    options.clear();
    drive = {};
    Files::set({});
    game.clear();
    details = {};
    pixelFormat = RETRO_PIXEL_FORMAT_0RGB1555;
    av = {};
}

void Session::run() {
    if (loaded) core.run();
}

void Session::reset() {
    if (loaded) core.reset();
}

void Session::setButtons(uint32_t down) {
    buttons.store(down);
    tapped.fetch_or(down);
}

void Session::setSticks(int leftX, int leftY, int rightX, int rightY) {
    int values[] = {leftX, leftY, rightX, rightY};
    for (int i = 0; i < 4; i++) sticks[i] = int16_t(std::clamp(values[i], -32767, 32767));
}

uint32_t Session::rumble() {
    auto most = [](int i) -> uint32_t { return peaks[i].exchange(motors[i]); };
    return most(0) << 16 | most(1);
}

unsigned Session::discs() { return loaded && drive.get_num_images ? drive.get_num_images() : 0; }
unsigned Session::disc() { return loaded && drive.get_image_index ? drive.get_image_index() : 0; }

bool Session::setDisc(unsigned index) {
    if (index >= discs() || !drive.set_eject_state || !drive.set_image_index) return false;
    return drive.set_eject_state(true) && drive.set_image_index(index) && drive.set_eject_state(false);
}

double Session::framesPerSecond() { return av.timing.fps > 1 ? av.timing.fps : 60; }

double Session::sampleRate() { return av.timing.sample_rate > 1 ? av.timing.sample_rate : 48000; }

float Session::aspectRatio() { return aspect; }

std::vector<uint8_t> Session::battery() {
    if (!loaded) return {};
    auto data = static_cast<const uint8_t*>(core.get_memory_data(RETRO_MEMORY_SAVE_RAM));
    size_t size = core.get_memory_size(RETRO_MEMORY_SAVE_RAM);
    return data ? std::vector<uint8_t>(data, data + size) : std::vector<uint8_t>();
}

void Session::setBattery(const std::vector<uint8_t>& saved) {
    if (!loaded) return;
    auto data = static_cast<uint8_t*>(core.get_memory_data(RETRO_MEMORY_SAVE_RAM));
    size_t size = core.get_memory_size(RETRO_MEMORY_SAVE_RAM);
    // Sizes can differ between versions of a core, or when a clock was added at the end.
    if (data) memcpy(data, saved.data(), std::min(size, saved.size()));
}

std::vector<uint8_t> Session::state() {
    if (!loaded) return {};
    std::vector<uint8_t> data(core.serialize_size());
    return !data.empty() && core.serialize(data.data(), data.size()) ? data : std::vector<uint8_t>();
}

bool Session::setState(const std::vector<uint8_t>& data) {
    if (!loaded || data.empty()) return false;
    if (usesChip) {
        // Mupen64Plus waits forever for a state that it doesn't accept: one that was cut off, or from another version or game.
        // It tells by what comes before the machine itself, which is the same in all of them that it does accept.
        constexpr size_t HEAD = 44;
        std::vector<uint8_t> own = state();
        // It can't do either before the console has been on for a moment, which nobody has to see or hear.
        Output* shown = std::exchange(output, nullptr);
        for (int i = 0; i < 60 && own.empty(); i++) {
            core.run();
            own = state();
        }
        output = shown;
        if (data.size() != own.size() || own.size() < HEAD || !std::equal(own.begin(), own.begin() + HEAD, data.begin())) return false;
    }
    // Not every engine looks at the size, so one that was cut off would have it read beyond the end.
    std::vector<uint8_t> whole = data;
    whole.resize(std::max(data.size(), core.serialize_size()));
    return core.unserialize(whole.data(), whole.size());
}
