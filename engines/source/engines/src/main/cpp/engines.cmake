# The engines of JoyRide Engines, unchanged from their sources. All of them are under the GPL, version 2 or later, or something
# that goes with it. NOTICES.md links to exactly these sources: change both together.
include(${CMAKE_CURRENT_LIST_DIR}/../../../../player/src/main/cpp/engine.cmake)
enable_language(ASM)

# FCEUmm, for NES
engine_source(fceumm libretro-fceumm dac51b8e48afffb0532190972b94e4a5aea7d6f1 bff61a947eb9bc59e90104fce2f0baf04abb55c49fea1f46ed38df2d16503baa)
set(S ${fceumm_SOURCE_DIR}/src)
set(C ${S}/drivers/libretro/libretro-common)
file(GLOB files CONFIGURE_DEPENDS ${S}/*.c ${S}/boards/*.c ${S}/input/*.c)
set(common compat/compat_posix_string.c compat/compat_snprintf.c compat/compat_strcasestr.c compat/compat_strl.c compat/fopen_utf8.c
    encodings/encoding_crc32.c encodings/encoding_utf.c features/features_cpu.c file/file_path.c file/file_path_io.c streams/file_stream.c
    string/rstrtod.c string/stdstring.c time/rtime.c vfs/vfs_implementation.c)
list(TRANSFORM common PREPEND ${C}/)
add_library(fceumm_libretro SHARED ${files} ${common} ${S}/ntsc/nes_ntsc.c ${S}/drivers/libretro/libretro.c ${S}/drivers/libretro/libretro_dipswitch.c)
target_include_directories(fceumm_libretro PRIVATE ${S}/drivers/libretro ${C}/include ${S} ${S}/ntsc)
target_compile_definitions(fceumm_libretro PRIVATE __LIBRETRO__ PATH_MAX=1024 FCEU_VERSION_NUMERIC=9901 FRONTEND_SUPPORTS_RGB565 HAVE_NTSC_FILTER
    PSS_STYLE=1 GIT_VERSION="")
target_link_libraries(fceumm_libretro PRIVATE m)
target_link_options(fceumm_libretro PRIVATE -Wl,-version-script=${S}/drivers/libretro/link.T)

# PCSX ReARMed, for PlayStation. This follows its jni/Android.mk.
engine_source(pcsx pcsx_rearmed e18c57469424764a191275868fa292da5899cb42 cab06e724c17d0b5122dcfa735d548f92fc5debc17a3a726ab792b8572024aff)
set(S ${pcsx_SOURCE_DIR})
set(C ${S}/deps/libretro-common)
set(CHD ${S}/deps/libchdr)
set(core cdriso cdrom cdrom-async cheat database decode_xa mdec misc pad plugins ppf psxbios psxcommon psxcounters psxdma psxevents psxhw
    psxinterpreter psxmem r3000a sio spu gpu gte gte_nf gte_divider new_dynarec/emu_if)
list(TRANSFORM core PREPEND ${S}/libpcsxcore/)
list(TRANSFORM core APPEND .c)
set(plugins dfsound/dma.c dfsound/freeze.c dfsound/registers.c dfsound/spu.c dfsound/out.c dfsound/nullsnd.c gpulib/gpu.c gpulib/prim.c
    gpulib/vout_pl.c gpulib/gpu_async.c cdrcimg/cdrcimg.c gpu_neon/psx_gpu_if.c)
list(TRANSFORM plugins PREPEND ${S}/plugins/)
set(frontend main.c plugin.c cspace.c libretro.c pcsxr-threads.c)
list(TRANSFORM frontend PREPEND ${S}/frontend/)
file(GLOB chd CONFIGURE_DEPENDS ${CHD}/src/*.c)
list(APPEND chd ${CHD}/deps/lzma-26.02/src/LzmaDec.c ${CHD}/deps/zstd-1.5.7/zstddeclib.c)
set(common compat/compat_posix_string.c compat/fopen_utf8.c compat/compat_strl.c encodings/encoding_utf.c file/file_path.c file/file_path_io.c
    file/retro_dirent.c streams/file_stream.c streams/file_stream_transforms.c string/stdstring.c string/rstrtod.c time/rtime.c
    vfs/vfs_implementation.c features/features_cpu.c)
list(TRANSFORM common PREPEND ${C}/)
add_library(pcsx_libretro SHARED ${core} ${plugins} ${frontend} ${chd} ${common})
file(WRITE ${pcsx_BINARY_DIR}/revision.h "#define REV \"\"\n")
target_include_directories(pcsx_libretro PRIVATE ${pcsx_BINARY_DIR} ${S}/include ${C}/include ${CHD}/include ${CHD}/deps/lzma-26.02/include ${CHD}/deps/zstd-1.5.7)
target_compile_definitions(pcsx_libretro PRIVATE HAVE_CHD CHDR_SYSTEM_ZLIB HAVE_LIBRETRO NO_FRONTEND REARMED P_HAVE_MMAP=1 P_HAVE_PTHREAD=1
    P_HAVE_POSIX_MEMALIGN=1 USE_LIBRETRO_VFS USE_ASYNC_CDROM USE_ASYNC_GPU USE_ASYNC_SPU HAVE_RTHREADS NEON_BUILD TEXTURE_CACHE_4BPP
    TEXTURE_CACHE_8BPP GPU_NEON GIT_VERSION="" LIGHTREC_CUSTOM_MAP=0 LIGHTREC_ENABLE_THREADED_COMPILER=0 LIGHTREC_ENABLE_DISASSEMBLER=0
    LIGHTREC_NO_DEBUG=1)
target_compile_options(pcsx_libretro PRIVATE -ffast-math -ffunction-sections -fdata-sections)
if(CMAKE_SYSTEM_PROCESSOR MATCHES "aarch64|arm64")
    target_sources(pcsx_libretro PRIVATE ${CHD}/deps/lzma-26.02/Asm/arm64/LzmaDecOpt.S ${S}/libpcsxcore/new_dynarec/new_dynarec.c
        ${S}/libpcsxcore/new_dynarec/pcsxmem.c ${S}/libpcsxcore/gte_arm64.S ${S}/libpcsxcore/gte_nf_arm64.S
        ${S}/libpcsxcore/new_dynarec/linkage_arm64.S ${S}/plugins/gpu_neon/psx_gpu/psx_gpu_arm64_neon.S)
    target_compile_definitions(pcsx_libretro PRIVATE Z7_LZMA_DEC_OPT NDRC_THREAD)
else() # Computers, for testing. They need another translator for the console's processor.
    set(L ${S}/deps/lightrec)
    set(lightrec blockcache constprop disassembler emitter interpreter lightrec memmanager optimizer regcache recompiler reaper tlsf/tlsf)
    list(TRANSFORM lightrec PREPEND ${L}/)
    set(lightning jit_disasm jit_memory jit_names jit_note jit_print jit_size lightning)
    list(TRANSFORM lightning PREPEND ${S}/deps/lightning/lib/)
    set(files ${lightrec} ${lightning})
    list(TRANSFORM files APPEND .c)
    target_sources(pcsx_libretro PRIVATE ${files} ${S}/libpcsxcore/lightrec/plugin.c ${S}/plugins/gpu_neon/psx_gpu/psx_gpu_simd.c)
    target_include_directories(pcsx_libretro PRIVATE ${S}/deps/lightning/include ${L} ${L}/tlsf ${S}/include/lightning ${S}/include/lightrec)
    target_compile_definitions(pcsx_libretro PRIVATE LIGHTREC LIGHTREC_STATIC LIGHTREC_CODE_INV=0 SIMD_BUILD)
    target_compile_options(pcsx_libretro PRIVATE -mssse3)
endif()
target_link_libraries(pcsx_libretro PRIVATE z m)
target_link_options(pcsx_libretro PRIVATE -Wl,-version-script=${S}/frontend/libretro-version-script -Wl,--gc-sections)
if(ANDROID)
    target_link_libraries(pcsx_libretro PRIVATE log)
else()
    find_package(Threads REQUIRED)
    target_link_libraries(pcsx_libretro PRIVATE Threads::Threads)
endif()

set(ENGINES fceumm_libretro pcsx_libretro)
foreach(engine ${ENGINES})
    finish_engine(${engine})
endforeach()
