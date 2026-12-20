name: AetherDSP ARM64 Builder

on:
  workflow_dispatch:
  push:
    branches:
      - master
    paths:
      - ".github/workflows/build.yml"

permissions:
  contents: read

concurrency:
  group: aetherdsp-${{ github.ref }}
  cancel-in-progress: true

jobs:
  build:
    name: Build AetherDSP v0.2 Alpha
    runs-on: ubuntu-24.04
    timeout-minutes: 60

    steps:
      - name: Download source
        uses: actions/checkout@v4
        with:
          submodules: recursive
          persist-credentials: false

      - name: Validate Gradle wrapper
        uses: gradle/actions/wrapper-validation@v4

      - name: Setup Java 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "17"

      - name: Check Android SDK
        shell: bash
        run: |
          set -e
          echo "Checking Android SDK"
          echo "$ANDROID_HOME"
          test -d "$ANDROID_HOME"
          ls "$ANDROID_HOME/build-tools"
          ls "$ANDROID_HOME/platforms"
          echo "sdk.dir=$ANDROID_HOME" > local.properties

      - name: Prepare Android tools
        shell: bash
        run: |
          set -e
          TOOLS="$ANDROID_HOME/build-tools/35.0.0"

          if [ ! -x "$TOOLS/apksigner" ]; then
            sdkmanager "build-tools;35.0.0"
          fi

          "$TOOLS/apksigner" version

      - name: Prepare Gradle
        shell: bash
        run: |
          chmod +x gradlew
          ./gradlew --version

      - name: Compile AetherDSP ARM64
        shell: bash
        run: |
          ./gradlew :app:assembleRootlessFdroidPreview --no-daemon --stacktrace --max-workers=2

      - name: Find APK files
        shell: bash
        run: |
          find app/build/outputs -name "*.apk"

      - name: Create temporary test signing key
        shell: bash
        run: |
          keytool -genkeypair \
            -keystore "$RUNNER_TEMP/test.jks" \
            -storepass android \
            -keypass android \
            -alias aether \
            -keyalg RSA \
            -keysize 2048 \
            -validity 10000 \
            -dname "CN=AetherDSP Test"

      - name: Sign ARM64 APK
        shell: bash
        run: |
          set -euo pipefail

          TOOLS="$ANDROID_HOME/build-tools/35.0.0"

          mkdir -p output

          APK=$(find app/build/outputs/apk \
            -type f \
            -name "*arm64-v8a*.apk" \
            -print -quit)

          if [ -z "$APK" ]; then
            echo "ARM64 APK not found"
            exit 1
          fi

          echo "Found APK: $APK"

          "$TOOLS/zipalign" -f -P 16 4 \
            "$APK" \
            "$RUNNER_TEMP/aligned.apk"

          "$TOOLS/apksigner" sign \
            --ks "$RUNNER_TEMP/test.jks" \
            --ks-key-alias aether \
            --ks-pass pass:android \
            --key-pass pass:android \
            --out output/AetherDSP-v0.2.0-ARM64.apk \
            "$RUNNER_TEMP/aligned.apk"

      - name: Verify APK signature
        shell: bash
        run: |
          set -e

          TOOLS="$ANDROID_HOME/build-tools/35.0.0"

          "$TOOLS/apksigner" verify \
            --verbose \
            --print-certs \
            output/AetherDSP-v0.2.0-ARM64.apk

      - name: Verify application identity
        shell: bash
        run: |
          set -e

          TOOLS="$ANDROID_HOME/build-tools/35.0.0"

          APK="output/AetherDSP-v0.2.0-ARM64.apk"

          "$TOOLS/aapt" dump badging "$APK" \
            > "$RUNNER_TEMP/apk-info.txt"

          grep "^package:" "$RUNNER_TEMP/apk-info.txt"

          grep "^application-label:" "$RUNNER_TEMP/apk-info.txt" || true

          grep "^sdkVersion:" "$RUNNER_TEMP/apk-info.txt" || true

          grep "^targetSdkVersion:" "$RUNNER_TEMP/apk-info.txt" || true

          grep "^native-code:" "$RUNNER_TEMP/apk-info.txt" || true

          if ! grep -Fq "package: name='com.aetherdsp.audio'" "$RUNNER_TEMP/apk-info.txt"; then
            echo "Unexpected application ID"
            exit 1
          fi

          echo "AetherDSP application ID confirmed"

      - name: Generate APK information
        shell: bash
        run: |
          set -e

          APK="output/AetherDSP-v0.2.0-ARM64.apk"

          echo "AetherDSP v0.2.0 Alpha"

          ls -lh "$APK"

          sha256sum "$APK"

          echo "## AetherDSP Build Report" >> "$GITHUB_STEP_SUMMARY"

          echo "Version: 0.2.0 Alpha" >> "$GITHUB_STEP_SUMMARY"

          echo "Architecture: ARM64" >> "$GITHUB_STEP_SUMMARY"

          echo "Variant: Rootless F-Droid Preview" >> "$GITHUB_STEP_SUMMARY"

          echo "Signing: Temporary test key" >> "$GITHUB_STEP_SUMMARY"

          echo "APK size: $(du -h "$APK" | cut -f1)" >> "$GITHUB_STEP_SUMMARY"

      - name: Upload AetherDSP APK
        uses: actions/upload-artifact@v4
        with:
          name: AetherDSP-v0.2.0-ARM64
          path: output/AetherDSP-v0.2.0-ARM64.apk
          if-no-files-found: error
          retention-days: 14 
