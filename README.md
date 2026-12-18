# Bluetooth Frenzy

Native Android app for discovering and selecting two paired Bluetooth audio devices.

## Platform limitation

Most Android phones only expose one Bluetooth A2DP output at a time. An app cannot
force two independent speakers to receive synchronized audio unless the phone
manufacturer, Bluetooth chipset, or audio protocol (for example Dual Audio or
Auracast) provides that feature. This app shows paired devices and requests A2DP
connections through Android APIs, but it is not a universal stereo/sync solution.

## Build

Open this repository in Android Studio, select the `app` configuration, and run it
on a physical Android device. Android emulators generally do not provide real
Bluetooth speakers.

Minimum Android: API 26 (Android 8). Recommended: Android 12 or newer for
runtime Bluetooth permissions.
