cmake_minimum_required(VERSION 3.22)
project(umbratum C)

add_library(umbratum SHARED
    src/main/cpp/main.c
    src/main/cpp/world.c
    src/main/cpp/world.c
)

target_link_libraries(umbratum
    android
    log
    EGL
    GLESv3
)
