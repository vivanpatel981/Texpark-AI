#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

KEYSTORE_FILE="${KEYSTORE_PATH:-${ROOT_DIR}/my-upload-key.jks}"

if [ -z "${STORE_PASSWORD:-}" ] || [ -z "${KEY_PASSWORD:-}" ]; then
  echo "ERROR: STORE_PASSWORD and KEY_PASSWORD environment variables are required." >&2
  echo "Set them in GitHub Repository Settings -> Secrets and variables -> Actions." >&2
  exit 1
fi

if [ -n "${UPLOAD_KEYSTORE_BASE64:-}" ]; then
  echo "Restoring upload keystore from UPLOAD_KEYSTORE_BASE64..."
  printf '%s' "${UPLOAD_KEYSTORE_BASE64}" | base64 --decode > "${KEYSTORE_FILE}"
  GENERATED_KEYSTORE="false"
else
  echo "Generating new RSA-2048 upload keystore (alias: upload)..."
  rm -f "${KEYSTORE_FILE}"
  keytool -genkeypair -noprompt \
    -keystore "${KEYSTORE_FILE}" \
    -storetype PKCS12 \
    -keyalg RSA \
    -keysize 2048 \
    -validity 9125 \
    -alias upload \
    -storepass "${STORE_PASSWORD}" \
    -keypass "${KEY_PASSWORD}" \
    -dname "CN=Texpark AI, OU=Mobile, O=Texpark, L=Unknown, S=Unknown, C=US"
  GENERATED_KEYSTORE="true"
fi

if [ -n "${GITHUB_OUTPUT:-}" ]; then
  echo "generated_keystore=${GENERATED_KEYSTORE}" >> "${GITHUB_OUTPUT}"
fi

echo "=== Upload Keystore Fingerprints (add SHA-1 to Firebase Console before Play release) ==="
keytool -list -v \
  -keystore "${KEYSTORE_FILE}" \
  -alias upload \
  -storepass "${STORE_PASSWORD}" | grep -E "SHA1:|SHA256:" || true

export KEYSTORE_PATH="${KEYSTORE_FILE}"
chmod +x gradlew
./gradlew :app:assembleRelease -x uploadCrashlyticsMappingFileRelease --no-daemon --stacktrace

APK_SRC="app/build/outputs/apk/release/app-release.apk"
if [ ! -f "${APK_SRC}" ]; then
  echo "ERROR: Expected release APK not found at ${APK_SRC}" >&2
  exit 1
fi

mkdir -p download
cp "${APK_SRC}" "download/Texpark-AI-releasable.apk"
rm -f "download/Texpark-AI-releasable.aab"

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -n "${SDK_DIR}" ] && [ -d "${SDK_DIR}/build-tools" ]; then
  APKSIGNER="$(find "${SDK_DIR}/build-tools" -name "apksigner" | sort -V | tail -n 1 || true)"
  if [ -n "${APKSIGNER}" ]; then
    echo "Verifying APK signature with ${APKSIGNER}..."
    "${APKSIGNER}" verify --print-certs "download/Texpark-AI-releasable.apk"
  fi
fi

ls -lh download/Texpark-AI-releasable.apk
