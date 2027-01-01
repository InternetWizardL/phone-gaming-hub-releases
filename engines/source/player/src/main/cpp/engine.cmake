# What every engine needs, whichever app it's for.
include(FetchContent)

function(engine_source name repository commit sha256)
    FetchContent_Declare(${name}
        URL https://codeload.github.com/libretro/${repository}/tar.gz/${commit}
        URL_HASH SHA256=${sha256}
        DOWNLOAD_NAME ${name}.tar.gz)
    FetchContent_GetProperties(${name})
    if(NOT ${name}_POPULATED)
        FetchContent_Populate(${name})
    endif()
    set(${name}_SOURCE_DIR ${${name}_SOURCE_DIR} PARENT_SCOPE)
    set(${name}_BINARY_DIR ${${name}_BINARY_DIR} PARENT_SCOPE)
endfunction()

function(finish_engine engine)
    target_compile_options(${engine} PRIVATE -O3 -w)
    target_compile_definitions(${engine} PRIVATE HAVE_NO_LANGEXTRA) # Their own menus in every language, which the player never shows
    target_link_options(${engine} PRIVATE -Wl,--no-undefined) # Found out here rather than on a phone.
    if(ANDROID)
        target_compile_definitions(${engine} PRIVATE ANDROID)
        # Phones with 16 KB memory pages refuse libraries that are laid out for 4 KB ones. The engines are full of tables with
        # addresses, which Android 9 and newer can read in a form that takes a fraction of the space.
        target_link_options(${engine} PRIVATE -Wl,-z,max-page-size=16384 -Wl,--pack-dyn-relocs=relr -Wl,--use-android-relr-tags)
    endif()
endfunction()
