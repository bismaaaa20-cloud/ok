cmake_minimum_required(VERSION 3.22.1)
project(bsblox LANGUAGES C CXX)

include(FetchContent)

set(LUAU_BUILD_CLI OFF CACHE BOOL "" FORCE)
set(LUAU_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LUAU_BUILD_WEB OFF CACHE BOOL "" FORCE)

FetchContent_Declare(
    luau
    GIT_REPOSITORY https://github.com/luau-lang/luau.git
    GIT_TAG 0.744
    GIT_SHALLOW TRUE
)

FetchContent_MakeAvailable(luau)

add_library(bsblox SHARED native-lib.cpp)

target_compile_features(bsblox PRIVATE cxx_std_17)
target_link_libraries(bsblox PRIVATE Luau.Compiler Luau.VM log)
