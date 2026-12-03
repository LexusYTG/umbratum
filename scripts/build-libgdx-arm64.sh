#!/usr/bin/env bash
set -euo pipefail

SRC_ROOT="${GDX_SRC_DIR:-$PWD/external/libgdx}"
WORK_DIR="${WORK_DIR:-$PWD/.build-libgdx}"
ABI="${ABI:-arm64-v8a}"
API_LEVEL="${API_LEVEL:-21}"
OUT_DIR="${OUT_DIR:-$PWD/app/src/main/jniLibs/$ABI}"

NDK_PATH="${ANDROID_NDK_HOME:-${NDK_HOME:-}}"
if [ -z "$NDK_PATH" ]; then
  for d in \
    "$HOME/android-sdk/ndk"/* \
    "/data/data/com.termux/files/home/android-sdk/ndk"/* \
    "$PREFIX/opt/android-ndk" \
    "$HOME/android-ndk"; do
    if [ -n "$d" ] && [ -d "$d/toolchains/llvm/prebuilt" ]; then
      NDK_PATH="$d"
      break
    fi
  done
fi

if [ -z "$NDK_PATH" ] || [ ! -d "$NDK_PATH/toolchains/llvm/prebuilt" ]; then
  echo "Error: no se encontró el NDK. Definí ANDROID_NDK_HOME o instalá el NDK en android-sdk/ndk." >&2
  exit 1
fi

HOST_TAG=""
for candidate in linux-x86_64 linux-aarch64 android-arm64; do
  if [ -d "$NDK_PATH/toolchains/llvm/prebuilt/$candidate/bin" ]; then
    HOST_TAG="$candidate"
    break
  fi
done

if [ -z "$HOST_TAG" ]; then
  echo "Error: no se encontró toolchain llvm prebuilt en $NDK_PATH." >&2
  exit 1
fi

NATIVE_DIR="$SRC_ROOT/gdx/jni"
if [ ! -d "$NATIVE_DIR" ]; then
  echo "Error: no se encontró $NATIVE_DIR. Inicializá el submódulo con: git submodule update --init --recursive" >&2
  exit 1
fi

TOOLCHAIN_BIN="$NDK_PATH/toolchains/llvm/prebuilt/$HOST_TAG/bin"
CC="$TOOLCHAIN_BIN/aarch64-linux-android${API_LEVEL}-clang"
CXX="$TOOLCHAIN_BIN/aarch64-linux-android${API_LEVEL}-clang++"

if [ ! -x "$CXX" ]; then
  echo "Error: no se encontró el compilador $CXX" >&2
  exit 1
fi

mkdir -p "$WORK_DIR" "$OUT_DIR"

JNI_INCLUDES=()
if [ -n "${JAVA_HOME:-}" ] && [ -d "$JAVA_HOME/include" ]; then
  JNI_INCLUDES+=("-I$JAVA_HOME/include")
  for sysdir in "$JAVA_HOME/include"/*/; do
    [ -d "$sysdir" ] && JNI_INCLUDES+=("-I$sysdir")
  done
fi

SRCS=()
while IFS= read -r -d '' file; do
  SRCS+=("$file")
done < <(find "$NATIVE_DIR" -type f \( -name "*.c" -o -name "*.cpp" \) -print0)

if [ "${#SRCS[@]}" -eq 0 ]; then
  echo "Error: no se encontraron archivos fuente nativos en $NATIVE_DIR." >&2
  exit 1
fi

OBJ_DIR="$WORK_DIR/obj-$ABI"
mkdir -p "$OBJ_DIR"

COMMON_FLAGS=(
  -O2
  -fPIC
  -DNDEBUG
  -D__ANDROID__
  "-I$NATIVE_DIR"
  "${JNI_INCLUDES[@]}"
)

OBJS=()
idx=0
for src in "${SRCS[@]}"; do
  obj="$OBJ_DIR/obj_${idx}.o"
  idx=$((idx + 1))
  if [[ "$src" == *.cpp ]]; then
    "$CXX" "${COMMON_FLAGS[@]}" -std=c++17 -c "$src" -o "$obj"
  else
    "$CC" "${COMMON_FLAGS[@]}" -std=c11 -c "$src" -o "$obj"
  fi
  OBJS+=("$obj")
done

"$CXX" -shared -fPIC \
  "${OBJS[@]}" \
  -llog -landroid -lGLESv2 -lm \
  -Wl,-soname,libgdx.so \
  -o "$OUT_DIR/libgdx.so"

echo "Listo: $OUT_DIR/libgdx.so generado desde $NATIVE_DIR"
