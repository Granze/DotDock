# DotDock for Android

The launcher targets SDK 35 and requires API 29 or later. Voice commands and the optional call display require Android 12 or later. The previous prototype used the application ID `it.granze.duetto`. The app ID and profile binding remain stable for upgrades. An existing work profile binding preserves the two-card layout unless single-account mode was explicitly chosen.

## Build

In a disposable Linux container with JDK 17, Android SDK Platform 35 and Android Build Tools 35.0.0, set `ANDROID_HOME` and run `bash build.sh` from this directory. The script runs the Java tests, compiles, aligns, signs and verifies `build/DotDock.apk`. Gradle files are included for Android Studio.

Mount a private writable location outside the source tree as `SIGN` to reuse your signing key. The default is the ignored directory `signing/`. Back up both files there privately. A different signing key cannot update a previously installed APK. Removing an Android work profile deletes its local data.

## Test fixture

Use a separate virtual Android device for tests. With the same toolchain, run `FIXTURE=yes bash build.sh` to build `Test.apk`, which expects `it.granze.prova` instead of ChatGPT. The fixture has the same launcher ID as the regular build. Never distribute it. To compile its standalone target, export `BT`, `PLATFORM`, `OUT` and `SIGN` as absolute paths matching build.sh, then run `bash test/fixture.sh` in the container. Install the resulting fixture.apk in the test profiles. Each copy displays its profile number and a separately stored marker.

On Android 12, authorize notification access for the test launcher in system settings. In the isolated emulator, launch the fixture activity `it.granze.prova/.Prova` with the string extra `mode` set to `message`, `incoming`, `ongoing` or `stop`. The first two should leave the clock on screen. Only the ongoing notification should show the example caller. Removing it restores the clock. The test target can generate synthetic call notifications and has no access to ChatGPT. Its test-only full screen intent permission is absent from DotDock.

The optional listener filters by exact package, Android profile serial, CallStyle template and ongoing type. It updates the display name and a 216 px avatar thumbnail for the corresponding Android profile. A private, backup-excluded file stores the thumbnail with the profile serial and name. The card falls back to the initial when there is no matching image. If multiple eligible calls are present it shows the clock. The public call-type constants are available starting with API 34. Android 12 and 13 are supported only if the notification contains those same values. See [Android CallStyle](https://developer.android.com/reference/android/app/Notification.CallStyle) and [listener restrictions for work profiles](https://developer.android.com/reference/android/service/notification/NotificationListenerService).

## Language and display

Android selects English by default or Italian from `values-it`. The date follows the selected locale. The four clock styles keep the same indices across languages. Fuzzy Clock always uses English. Switching languages preserves the learned name, avatar and acoustic template.

Automatic brightness uses [the Android ambient light sensor](https://developer.android.com/develop/sensors-and-location/sensors/sensors_environment) while the personal activity is in the foreground. Short shadows are ignored. The display brightens after 0.75 seconds and dims after 2.2 seconds, then fades to the new level. The clock uses warmer colors near darkness. Light readings stay in memory. Brightness applies only to [the app window](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#screenBrightness) and its temporary clock during call setup.

Switch automatic brightness off for a fixed level between 3% and 100%. This is also the fallback on devices without the sensor. On upgrade, users who enabled the previous night mode start at a fixed 4% so their clock stays dim. Other users start in automatic mode when available.

## Battery temperature

The personal activity listens for [battery changes](https://developer.android.com/reference/android/content/Intent#ACTION_BATTERY_CHANGED) and thermal status changes while visible. Preferences show the latest battery temperature in °C, or “Unavailable” when the battery or reading is missing. Readings stay in memory. There is no polling, new permission or charging control.

The clock shows a banner when Android reports [battery overheating](https://developer.android.com/reference/android/os/BatteryManager#BATTERY_HEALTH_OVERHEAT) or [severe thermal throttling or worse](https://developer.android.com/reference/android/os/PowerManager#THERMAL_STATUS_SEVERE). It stays visible in **Time only** and clears when both conditions clear. The short transition clock takes a snapshot at call setup. The system-wide warning can originate from a different sensor. The availability of both signals depends on the device. Follow [Google’s cooling guidance](https://support.google.com/pixelphone/answer/9224138) if the phone gets hot.

The build runs `HeatTest` with synthetic changes, including missing readings and independent recovery of the two signals. To check a real device, compare the preference with the temperature in tenths of a degree from `adb shell dumpsys battery`. Do not heat the phone to test the banner.

## First call

On Android 12 and later, an unconfigured card shows **Set up calls**. The first call opens the Dot page without the accessibility overlay or an automatic tap, so Android can show the ChatGPT microphone prompt. Linking an installed work copy brings up the instructions first. The same guidance is available in **Help → First call**. The app does not grant permissions to ChatGPT.

A matching ongoing call notification or the user’s **Already done** choice completes onboarding for that Android user serial. A saved thumbnail matching the serial and Dot name preserves setup across upgrades from 0.6.1. The flag records onboarding completion only. It does not reflect later permission changes. Unlinking the work profile resets its onboarding status.

## Name discovery

When an Android profile has no saved Dot name and the accessibility service is connected (after first-call setup for a work profile), DotDock opens the ChatGPT Dot page in that profile. A read-only branch checks the header beside the unique call control twice. It returns without activating the control. If the structure changes the app falls back to the profile label until a compatible call provides the name. The name is stored against the Android user serial in private preferences and published in local Android shortcut labels. See the [Android accessibility service reference](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService).

## Voice command

Each slot can store three quantized acoustic feature sequences in the app’s private preferences. The local detector uses an energy gate, mel-frequency cepstral features and dynamic time warping. It requires an isolated utterance, rejects ambiguous matches and has no speaker authentication. Launching the menu suspends listening. **Calls → Voice setup → Forget wake phrase** removes the saved template for that profile. To open a profile without calling, use **Shortcuts → Open ChatGPT**.

For an explicit button press or a trained voice match, the launcher opens the ChatGPT Dot page via a package-scoped Android link. The optional accessibility service checks for the exact Dot marker and one visible Chiama or Call description. It waits for a consistent window, makes one accessibility click and waits for an ongoing call notification in the selected Android profile. While the service waits for the call it draws a temporary clock using TYPE_ACCESSIBILITY_OVERLAY. A tap dismisses it without forwarding the touch to ChatGPT. Locking the phone, switching apps or reaching the timeout also dismisses it. If the screen is unfamiliar, the service times out. There is no coordinate fallback. The page selects the actual Dot. Validate that selection after switching ChatGPT accounts.

On a Pixel 3a running Android 12, voice testing with both profiles enabled in 0.6.1 confirmed that each name selected its own ChatGPT copy and that listening resumed after each call. Check both profiles on each new device. For a managed profile, open the work copy of DotDock once so its work-only page launcher becomes available. Managed profile restrictions may block this flow. The emulator fixture only covers profile routing and the call display. A real ChatGPT build is required for hands-free integration tests.

## Licensing

The software and documentation use the [MIT License](../LICENSE). The [logo and icon](../brand/NOTICE.txt) are reserved. Both notices are bundled in the APK under `assets/`. The menu entry **Help → Licenses** opens them offline.
