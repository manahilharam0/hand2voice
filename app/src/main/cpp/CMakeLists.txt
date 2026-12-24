cmake_minimum_required(VERSION 3.22.1)
project("hand2voice")

add_definitions(-DWHISPER_VERSION="1.0.0")
add_definitions(-DWHISPER_BUILD_TAG="")
add_definitions(-DGGML_BUILD_TAG="")
add_definitions(-DGGML_VERSION="0.1.0")
add_definitions(-DGGML_COMMIT="unknown")
add_definitions(-DGGML_USE_CPU)

file(GLOB WHISPER_SOURCES
        "${CMAKE_CURRENT_SOURCE_DIR}/*.cpp"
        "${CMAKE_CURRENT_SOURCE_DIR}/*.c"
)

file(GLOB GGML_CPU_SOURCES
        "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/*.cpp"
        "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/*.c"
)

# Architecture-specific sources: ARM phone ke liye arm, emulator ke liye x86
if(ANDROID_ABI STREQUAL "arm64-v8a")
    file(GLOB GGML_CPU_ARCH_SOURCES
            "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/arch/arm/*.cpp"
            "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/arch/arm/*.c"
    )
    set(GGML_ARCH_INCLUDE "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/arch/arm")
elseif(ANDROID_ABI STREQUAL "x86_64")
    file(GLOB GGML_CPU_ARCH_SOURCES
            "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/arch/x86/*.cpp"
            "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/arch/x86/*.c"
    )
    set(GGML_ARCH_INCLUDE "${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/arch/x86")
endif()

add_library(
        whisper
        SHARED
        ${WHISPER_SOURCES}
        ${GGML_CPU_SOURCES}
        ${GGML_CPU_ARCH_SOURCES}
        whisper_jni.cpp
)

target_include_directories(whisper PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}
        ${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu
        ${CMAKE_CURRENT_SOURCE_DIR}/ggml-cpu/arch
        ${GGML_ARCH_INCLUDE}
)

target_compile_options(whisper PRIVATE
        -O3
        -DNDEBUG
)

find_library(log-lib log)

target_link_libraries(
        whisper
        ${log-lib}
        android
)