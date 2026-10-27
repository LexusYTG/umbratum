#!/data/data/com.termux/files/usr/bin/bash
cd "$(dirname "$0")"
export ANDROID_HOME=$HOME/android-sdk
export PATH=$HOME/termux-cmake-tools/bin:$PATH
$HOME/android-sdk/gradle/gradle-8.14.5/bin/gradle assembleDebug "$@"
