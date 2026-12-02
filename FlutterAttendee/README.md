# Flutter Event Attendee — CW g–h

Open this folder in Android Studio with the Flutter and Dart plugins. Select Flutter SDK 3.50.0 or later, run Pub get, open lib/main.dart, select a device and Run.

```text
flutter pub get
flutter analyze
flutter run
flutter build apk --release
```

The default HTTPS endpoint is the coursework Firebase Realtime Database. The public catalog contains no administrator contact information or credentials. No google-services.json is needed because the app uses Firebase's REST API. The settings dialog accepts another Firebase HTTPS database root.

lib/models defines typed event/session data, lib/data contains the REST repository and persistent preference adapter, lib/state contains the controller, and lib/ui contains Material screens. Name, exact date and favourite filters combine. Session details belong to their parent event. Favourite IDs include the device source and event UUID, with separate storage per database URL.

Refresh failures retain already loaded events and show a retry message. Favourite IDs survive process termination; event payloads are not cached across cold starts. A favourite for a deleted cloud event does not create a stale visible card.

Android uses NDK 27.1.12297006 consistently for the app and Android libraries. The shared_preferences Android backend depends on JNI, whose C sources are compiled by CMake; the application itself is written in Dart. Install that NDK from Android Studio SDK Tools if absent. The release APK is signed with a debug key for coursework installation. Android is the tested platform; the generated iOS/web scaffolding is included, with iOS requiring macOS/Xcode.

This source copy contains the runtime app. Automated test sources were moved to the separate cleanup backup. Run `flutter pub get` after opening the project to regenerate local plugin configuration.


Android uses Flutter's documented Skia fallback (EnableImpeller=false) because the tested Android 29 software GPU rejected an Impeller gradient shader. The setting also applies when installing the APK directly. Reassess it when upgrading Flutter or testing physical GPU performance.
