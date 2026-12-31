
cmake_minimum_required(VERSION 3.24)
project(Airthz LANGUAGES CXX)

if(NOT WIN32)
    message(FATAL_ERROR "Airthz requires Windows.")
endif()

if(NOT DEFINED ENV{JAVA_HOME})
    message(FATAL_ERROR "Set JAVA_HOME to JDK 21.")
endif()

set(JAVA_HOME "$ENV{JAVA_HOME}")

add_library(AirthzAgent SHARED
    src/NativeAgent.cpp
)

target_include_directories(AirthzAgent PRIVATE
    "${JAVA_HOME}/include"
    "${JAVA_HOME}/include/win32"
)

target_compile_features(AirthzAgent PRIVATE cxx_std_17)

target_compile_definitions(AirthzAgent PRIVATE
    WIN32_LEAN_AND_MEAN
    NOMINMAX
)

set_target_properties(AirthzAgent PROPERTIES
    OUTPUT_NAME "Airthz"
)
