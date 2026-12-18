# Bluetooth Frenzy

Bluetooth Frenzy is a native Android app for choosing two paired Bluetooth devices
and opening Android's Bluetooth settings to manage their connections.

## App structure

- **Frontend:** `app/src/main/res/layout/activity_main.xml` and
  `app/src/main/java/com/littledogs/bluetoothcombo/ui/MainActivity.kt` contain the
  screens, device selectors, status, and Android permission flow.
- **Bluetooth backend:** `app/src/main/java/com/littledogs/bluetoothcombo/bluetooth/BluetoothDeviceRepository.kt`
  reads the paired-device list and provides the system Bluetooth settings action.
- **Android platform:** Android owns Bluetooth pairing and audio routing. This
  project does not include a separate web server or remote backend.

## Build and run

1. Install Android Studio and its Android SDK (API 35).
2. Open this repository in Android Studio and let Gradle sync.
3. Connect an Android phone with developer options and USB debugging enabled.
4. Select the `app` run configuration and press **Run**.
5. Grant the Bluetooth permission, pair two speakers in Android settings, then
   return to Bluetooth Frenzy and use **Open Bluetooth settings**.

Minimum Android version: API 26 (Android 8). An emulator usually cannot test real
Bluetooth speakers.

## Simultaneous audio limitation

Android does not guarantee synchronized output to every Bluetooth speaker. Only
phones and speakers with suitable manufacturer features or audio protocols (such
as Dual Audio or Auracast) can play to multiple devices at once. The app cannot
bypass those hardware and system limits.
