# Torch Lite

A lightweight native Android flashlight app.

## Features
- One-tap flashlight on/off.
- Brightness slider on Android 13+ devices whose flash hardware supports torch strength control.
- Android 9 (API 28) and newer.
- No ads, analytics, internet permission, or account sign-in.

## Build
The GitHub Actions workflow builds a debug APK on pushes to the `main` branch. Open the repository's **Actions** tab and download the `torch-lite-apk` artifact after a successful run.

## Device notes
Flashlight brightness adjustment is hardware- and firmware-dependent. Devices without supported torch-strength control use standard on/off mode.

Build pipeline: Android SDK setup uses the runner's preinstalled command-line tools and installs only the required SDK packages.
