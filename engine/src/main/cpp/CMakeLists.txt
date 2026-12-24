cmake_minimum_required(VERSION 3.22)
project(zwrap_engine CXX C)

# The 7-Zip source is fetched at build time from the official release,
# pinned by version and SHA-256, instead of vendoring a thousand files
# into this repository. The pinned archive is the exact source the
# shipped library is built from.
include(FetchContent)
FetchContent_Declare(
    sevenzip
    URL https://github.com/ip7z/7zip/releases/download/26.06/7z2606-src.tar.xz
    URL_HASH SHA256=a4e374c8f864f51df48c2cfd0e1413ec3b2ea030deae852d6a655402ebb61ac4
)
FetchContent_MakeAvailable(sevenzip)

# Upstream 7-Zip ships only a zstd decoder, so compression comes from
# the official zstd library, pinned the same way.
FetchContent_Declare(
    zstd
    URL https://github.com/facebook/zstd/releases/download/v1.5.7/zstd-1.5.7.tar.gz
    URL_HASH SHA256=eb33e51f49a15e023950cd7825ca74a4a2b43db8354825ac24fc1b7ee09e6fa3
)
FetchContent_MakeAvailable(zstd)
file(GLOB ZSTD_SOURCES
    "${zstd_SOURCE_DIR}/lib/common/*.c"
    "${zstd_SOURCE_DIR}/lib/compress/*.c"
)

# Source list of the upstream Alone2 (7zz) bundle, resolved from its
# makefile.gcc and Format7zF/Arc_gcc.mak object lists, without asm
# optimizations so every ABI builds from the same portable C/C++ code.
file(STRINGS sevenzip-sources.txt SEVENZIP_SOURCES)
list(TRANSFORM SEVENZIP_SOURCES PREPEND "${sevenzip_SOURCE_DIR}/")

add_library(zwrap_engine SHARED
    jni_bridge.cpp
    ${SEVENZIP_SOURCES}
    ${ZSTD_SOURCES}
)

target_include_directories(zwrap_engine PRIVATE
    ${sevenzip_SOURCE_DIR}
    ${sevenzip_SOURCE_DIR}/CPP
    ${zstd_SOURCE_DIR}/lib
)

target_compile_definitions(zwrap_engine PRIVATE
    Z7_PROG_VARIANT_Z
    _REENTRANT
    _FILE_OFFSET_BITS=64
    _LARGEFILE_SOURCE
)

target_compile_options(zwrap_engine PRIVATE
    -Os
    -g0
    -ffunction-sections
    -fdata-sections
    -fvisibility=hidden
    -Wno-unused-parameter
    -Wno-unused-variable
    -Wno-sign-compare
)

# 16 KB page size alignment for current and future Android devices.
target_link_options(zwrap_engine PRIVATE
    -Wl,--gc-sections
    -Wl,--strip-all
    -Wl,-z,max-page-size=16384
    -Wl,-z,common-page-size=16384
)
