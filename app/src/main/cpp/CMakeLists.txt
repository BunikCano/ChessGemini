cmake_minimum_required(VERSION 3.22.1)
project(chessgemini)

add_library(chessgemini SHARED engine.cpp)

find_library(log-lib log)
target_link_libraries(chessgemini ${log-lib})
