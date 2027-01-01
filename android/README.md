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

## Screen power and low battery

**Keep screen on while charging** defaults to on. **Keep screen on while unplugged** defaults to off. The switches operate independently while the personal DotDock activity is visible. They use the window flag only. Android's system timeout and manual lock stay unchanged.

At 10% or less while unplugged, a warm-colored battery icon and percentage appear even in **Time only**. The clock stays centered and the date stays hidden. Reconnecting power or passing 10% restores the usual layout. The heat warning is independent. A missing battery reading never triggers a low-battery warning.

## Battery temperature

The personal activity listens for [battery changes](https://developer.android.com/reference/android/content/Intent#ACTION_BATTERY_CHANGED) and thermal status changes while visible. Preferences show the latest battery temperature in °C, or “Unavailable” when the battery or reading is missing. Readings stay in memory. There is no polling, new permission or charging control.

The clock shows a banner when Android reports [battery overheating](https://developer.android.com/reference/android/os/BatteryManager#BATTERY_HEALTH_OVERHEAT) or [severe thermal throttling or worse](https://developer.android.com/reference/android/os/PowerManager#THERMAL_STATUS_SEVERE). It stays visible in **Time only** and clears when both conditions clear. The short transition clock takes a snapshot at call setup. The system-wide warning can originate from a different sensor. The availability of both signals depends on the device. Follow [Google’s cooling guidance](https://support.google.com/pixelphone/answer/9224138) if the phone gets hot.

The build runs `HeatTest` with synthetic changes, including missing readings and independent recovery of the two signals. To check a real device, compare the preference with the temperature in tenths of a degree from `adb shell dumpsys battery`. Do not heat the phone to test the banner.

## First call

On Android 12 and later, an unconfigured card shows **Set up calls**. The first call opens the Dot page without the accessibility overlay or an automatic tap, so Android can show the ChatGPT microphone prompt. Linking an installed work copy brings up the instructions first. The same guidance is available in **Help → First call**. The app does not grant permissions to ChatGPT.

### ChatGPT notification channels

Enable **Call screen** in DotDock. In **Android Settings → Apps → ChatGPT → Notifications**, leave notifications on for each copy of ChatGPT, including the one with the briefcase. The table lists the two categories observed on a Pixel 3a running ChatGPT 1.2026.349.

| Italian label | Android channel ID | Purpose |
| --- | --- | --- |
| Codex Voce | `codex_realtime_voice` | Ongoing call. DotDock received the outgoing work-profile call on this channel and displayed the avatar and timer. |
| Chiamate in arrivo | `agent_voice_incoming_calls` | Incoming call alerts. This category alone did not deliver the ongoing notification. |

The other categories can be muted. Labels and IDs can change. DotDock filters by package, profile and ongoing CallStyle type, so the IDs above are for troubleshooting only. If a call is audible but no avatar appears, verify notification delivery for that profile before retraining the voice command.

A matching ongoing call notification or the user’s **Already done** choice completes onboarding for that Android user serial. A saved thumbnail matching the serial and Dot name preserves setup across upgrades from 0.6.1. The flag records onboarding completion only. It does not reflect later permission changes. Unlinking the work profile resets its onboarding status.

## Name discovery

When an Android profile has no saved Dot name and the accessibility service is connected (after first-call setup for a work profile), DotDock opens the ChatGPT Dot page in that profile. A read-only branch checks the header beside the unique call control twice. It returns without activating the control. If the structure changes the app falls back to the profile label until a compatible call provides the name. The name is stored against the Android user serial in private preferences and published in local Android shortcut labels. See the [Android accessibility service reference](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService).

## Voice command

Record “Hei” followed by the Dot’s name, for example “Hei Huginn”. The setup screen and all three prompts use the same prefix in both languages. Speak without pausing between the words. The detector compares the sound of the full phrase locally. It does not transcribe speech or enforce spelling.

Starting in 0.6.6, only phrase templates can arm the clock. DotDock disables name-only and unmarked templates, including those from 0.6.5. Previously enabled commands prompt for a replacement. Tap **Voice command** in preferences to record later. Existing phrase templates recorded in beta.7 or beta.8 retain their listening setting. A new successful recording replaces the previous template for that profile. A cancelled attempt leaves the previous template untouched.

Each enrollment example still requires 50 feature frames. During listening and testing, the phrase must reach 72% of the median training length and at least 45 frames (15 per third). This lets a short phrase be spoken a little faster. The matcher checks the first and last thirds against at least two examples. When the overall score is below 90% of the limit and the lead over the other Dot exceeds 0.08, one ending can score up to 0.42 if its prefix scores below 0.30. Both prefixes and at least one ending still have to pass the usual 0.38 cutoff. Enrollment keeps the original checks. The score limit is capped at 0.26 and the minimum score gap between two Dots is 0.04. These values are experimental.

The detector drops a burst of up to 80 ms followed by at least 140 ms of quiet, so a preceding tap can stay separate from the phrase. The clock discards overlong sounds. If the background has become louder and stays steady for a second after that cutoff, the detector can adjust its noise estimate and wait for a fresh command.

**Calls → Voice setup → Test without calling** checks up to three attempts with the same detector as the clock. It compares the selected template with the other enabled templates. The test stops early after a timeout or prolonged sound. It releases the microphone before showing the result. It cannot dial, save a recording or replace a template.

Each slot can store three quantized acoustic feature sequences in the app’s private preferences. The local detector uses an energy gate, mel-frequency cepstral features and dynamic time warping. It requires an isolated utterance, rejects ambiguous matches and has no speaker authentication. Launching the menu suspends listening. **Calls → Voice setup → Forget wake phrase** removes the saved template for that profile. To open a profile without calling, use **Shortcuts → Open ChatGPT**.

A recognized voice command shows **Cancel** for one second before dialing. Tapping the Dot card skips that countdown.

For an explicit button press or a trained voice match, the launcher opens the ChatGPT Dot page via a package-scoped Android link. The optional accessibility service checks for the exact Dot marker and one visible Chiama or Call description. It waits for a consistent window, makes one accessibility click and waits for an ongoing call notification in the selected Android profile.

The service draws the clock in a temporary `TYPE_ACCESSIBILITY_OVERLAY` window. Once it confirms the call for the requested profile, it shows the avatar and timer in that same window while the main activity returns. Both views use the same notification and timer base.

During dialing, DotDock reads the saved thumbnail for the selected profile and Dot name on a background thread. Both call views can use it once a matching ongoing call is confirmed. ChatGPT sometimes supplies a generic bitmap first. If that first image differs from the saved one, DotDock keeps the saved one until the notification supplies a different image. Repeated copies of the first bitmap cannot overwrite the thumbnail. If there is no matching thumbnail, the call shows the notification image or the initial.

A tap dismisses the temporary window without forwarding the touch to ChatGPT. Locking the phone, switching to another app or reaching the timeout also dismisses it.

On a Pixel 3a running Android 12L, Android briefly faded the clock when it prepared ChatGPT for portrait while DotDock was locked to landscape. For the most consistent transition, position the phone upright in its landscape stand with the USB-C port on the right and allow Android to rotate to that orientation. The landscape switch in DotDock applies to DotDock. It does not change the system rotation setting.

During a request only, the service asks Android to track interactive windows. When Android loses the active root during a profile change, the fallback checks the focused application window and still requires the ChatGPT package, Dot marker and unique enabled phone control. An expired control can be reacquired before the first click. A click is never repeated. If the screen is unfamiliar, the service times out. There is no coordinate fallback.

For USB debugging, `adb shell dumpsys activity service it.granze.duetto/.DotAccess` reports a single in-memory stage code with no message text, account identifier or audio. A new request replaces it. During a user-initiated test DotDock also reports per-attempt technical results, including duration, signal level and comparison scores. Scores and limits are in thousandths. This separate report expires after 90 seconds or when the test is closed.

The page selects the actual Dot. Validate that selection after switching ChatGPT accounts.

On a Pixel 3a running Android 12, voice testing with both profiles enabled in 0.6.1 confirmed that each name selected its own ChatGPT copy and that listening resumed after each call. Check both profiles on each new device. For a managed profile, open the work copy of DotDock once so its work-only page launcher becomes available. Managed profile restrictions may block this flow. The emulator fixture only covers profile routing and the call display. A real ChatGPT build is required for hands-free integration tests.

## Licensing

The software and documentation use the [MIT License](../LICENSE). The [logo and icon](../brand/NOTICE.txt) are reserved. Both notices are bundled in the APK under `assets/`. The menu entry **Help → Licenses** opens them offline.
