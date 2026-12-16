#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
NATIVE_DIR="${SCRIPT_DIR}/../native"
JNI_LIBS_DIR="${SCRIPT_DIR}/../src/main/jniLibs"

export PATH="${HOME}/.cargo/bin:${PATH}"

if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
    SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-${HOME}/Library/Android/sdk}}"
    if [[ -d "${SDK_DIR}/ndk" ]]; then
        LATEST_NDK="$(ls -1 "${SDK_DIR}/ndk" | sort -V | tail -n 1)"
        if [[ -n "${LATEST_NDK}" ]]; then
            export ANDROID_NDK_HOME="${SDK_DIR}/ndk/${LATEST_NDK}"
        fi
    fi
fi

if [[ -z "${ANDROID_NDK_HOME:-}" || ! -d "${ANDROID_NDK_HOME}" ]]; then
    echo "Error: ANDROID_NDK_HOME is not set and no NDK found in Android SDK." >&2
    exit 1
fi

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-${HOME}/Library/Android/sdk}}"
if [[ -d "${SDK_DIR}/cmake" ]]; then
    LATEST_CMAKE="$(ls -1 "${SDK_DIR}/cmake" | sort -V | tail -n 1)"
    if [[ -n "${LATEST_CMAKE}" && -d "${SDK_DIR}/cmake/${LATEST_CMAKE}/bin" ]]; then
        export PATH="${SDK_DIR}/cmake/${LATEST_CMAKE}/bin:${PATH}"
    fi
fi

TARGETS=("arm64-v8a" "x86_64")
if [[ "${BUILD_ALL_ABIS:-0}" == "1" ]]; then
    TARGETS=("arm64-v8a" "armeabi-v7a" "x86_64")
fi

mkdir -p "${JNI_LIBS_DIR}"

CMD=(cargo ndk)
for abi in "${TARGETS[@]}"; do
    CMD+=(-t "${abi}")
done
CMD+=(-o "${JNI_LIBS_DIR}" --platform 26 build -p parabox_whatsapp_jni --release)

echo "Using ANDROID_NDK_HOME=${ANDROID_NDK_HOME}"
echo "Building targets: ${TARGETS[*]}"
(cd "${NATIVE_DIR}" && "${CMD[@]}")
echo "Built JNI libraries into ${JNI_LIBS_DIR}"
