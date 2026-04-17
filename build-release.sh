#!/bin/bash

# Script to build release version of Moreplex Plus

echo "Building release version of Moreplex Plus..."
echo "Version: 1.5 (Build 6)"

# Clean the project
./gradlew clean

# Build release AAB (Android App Bundle)
./gradlew bundleRelease

# Build release APK
./gradlew assembleRelease

echo "Build completed!"
echo "Release files can be found at:"
echo "AAB: app/build/outputs/bundle/release/app-release.aab"
echo "APK: app/build/outputs/apk/release/app-release.apk"
echo ""
echo "Remember to sign the release build before uploading to Google Play!"
