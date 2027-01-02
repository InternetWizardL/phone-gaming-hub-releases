# The player without any engine: those come from the app that it's part of.
cmake_minimum_required(VERSION 3.22)
project(joyride C CXX)
add_library(joyride SHARED session.cpp files.cpp graphics.cpp android.cpp)
target_compile_features(joyride PRIVATE cxx_std_17)
target_compile_options(joyride PRIVATE -Wall -Wextra -Wno-missing-field-initializers)
target_link_libraries(joyride aaudio android log EGL GLESv3)
target_link_options(joyride PRIVATE -Wl,-z,max-page-size=16384 -Wl,--pack-dyn-relocs=relr -Wl,--use-android-relr-tags)
