<h1 align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="brand/wordmark-ivory.svg">
    <img src="brand/wordmark.svg" width="350" alt="DotDock">
  </picture>
</h1>

<p align="center">
  Turn a spare Android phone into a bedside clock. Say your ChatGPT Dot’s name to call it.
</p>

<p align="center">
  <a href="https://granze.net/DotDock/">Try the clocks</a> ·
  <a href="https://github.com/Granze/DotDock/releases/download/v0.6.5/DotDock-0.6.5.apk"><strong>Download the APK</strong></a> ·
  <a href="https://github.com/Granze/DotDock/releases/tag/v0.6.5">Release notes</a> ·
  <a href="hardware/pixel-3a/README.md">Print the case</a> ·
  <a href="docs/prova.md">Guida in italiano</a>
</p>

![DotDock showing 07:32 on a wooden bedside table, with a white front and a sage green back](docs/images/dotdock-bedside.jpg)

*Concept render of the optional Pixel 3a enclosure in white and sage. The printed fit still needs testing.*

When you say the name, the clock stays on screen until the call connects. Then you see your Dot’s avatar, name and a timer. When the call ends, the clock returns and listening resumes. The phone works on its own after setup.

## Get started

The clock runs on **Android 10 or later**. Voice calls require **Android 12 or later**, the [ChatGPT Android app](https://play.google.com/store/apps/details?id=com.openai.chatgpt) and an account that can already call a Dot.

1. Install the [signed APK](https://github.com/Granze/DotDock/releases/tag/v0.6.5) or [build it from source](android/README.md). Tap anywhere on the clock to open preferences.
2. Enable **Call screen** to let DotDock recognize an ongoing ChatGPT call. On your Dot card, select **Set up calls → Open ChatGPT**.
3. Check the name in ChatGPT, tap the phone icon and allow ChatGPT to use the microphone when prompted. Say goodbye and return to DotDock. You can revisit these steps under **Help → First call**.
4. Enable **Automatic dialing** and review the Android accessibility prompt. Tap the card to try a call. To open ChatGPT without calling, use **Shortcuts → Open ChatGPT**.
5. Turn on **Voice command** and allow DotDock to use the microphone. Say the name three times, pausing between repetitions. When the clock returns, wait two seconds and say the name once.

Open the menu to pause listening. To teach the name again, go to **Calls → Voice setup**. During a call, the sage dot at the top right opens preferences.

### A second account is optional

Choose **Add a second account** to link an Android work profile. If you create one, Android asks you to make DotDock the administrator of that profile. Cancel if Android offers to replace an existing profile. Removing a work profile deletes its local data.

Sign in to the second copy of ChatGPT, marked with a briefcase. Make a first call there to grant microphone access, then teach the second name in the **personal** copy of DotDock. Leave both voice switches on.

Each name selects an Android profile. ChatGPT decides which Dot opens in that profile. Check the selected Dot after switching accounts. Work profile policies can limit app launches or notifications.

## Make it yours

- **Clock faces** include simple digits, bold digits, animated split flaps and a Fuzzy Clock that tells the time in English.
- **Time only** hides the date and battery and enlarges the clock.
- **Automatic brightness** follows the room’s light and uses warmer clock colors in the dark. Switch it off for a fixed brightness slider.
- **Battery temperature** appears in preferences. The clock shows a warning only when Android reports battery overheating or a severe or higher thermal status, even with **Time only** enabled.
- **Language** follows the phone’s preferences. DotDock supports Italian and English, with English as the fallback.

## Print the Pixel 3a case

The [enclosure](hardware/pixel-3a/README.md) holds a bare Pixel 3a in landscape at a 12° tilt. An angled USB-C cable exits at the back. The two shells print separately, so you can choose different colors for the front and back.

For a Bambu Lab A1 mini with a 0.4 mm nozzle, open the [PLA front](hardware/pixel-3a/Bambu/DotDock-01-Frontale-A1-mini-PLA.3mf) and [PETG rear](hardware/pixel-3a/Bambu/DotDock-02-Retro-A1-mini-PETG.3mf) as separate Bambu Studio projects. The rear project includes the recessed DotDock symbol. The generic models are unmarked.

Start with the [46 mm fit sample](hardware/pixel-3a/3MF/00-Provino-USB.3mf). Check your connector, cable clearance and guides before printing both shells. The [case download](https://github.com/Granze/DotDock/releases/download/v0.6.5/DotDock-Pixel-3a-0.6.5.zip) includes both Bambu Studio projects, FreeCAD, STEP, STL and generic 3MF files, plus illustrated assembly instructions in Italian.

### Got a different phone?

[Design your case](https://granze.net/DotDock/case-designer/) in the browser or open the [parametric model](hardware/parametric/) in OpenSCAD. The designer is in beta. Start with the thin fit frame, then check the USB-C adapter with the short sample. Custom exports contain geometry only. Select the printer and filament in your slicer.

## Website

[Open the live demo](https://granze.net/DotDock/) to switch between the four clock styles and toggle the date and battery. The clock uses local time and a sample battery level. The video shows a simulated call with Huginn. The [preferences screenshot](site/assets/two-dots.png) shows DotDock 0.6.5 running in an Android emulator. Huginn and Muninn are [fictional examples](docs/images/avatars/) for the personal and work profiles. The Android app uses your own Dot’s name and avatar. The website does not access the microphone or make calls.

Scroll through the [Pixel 3a enclosure](https://granze.net/DotDock/#case) or move the slider to separate the front frame, phone and rear shell. The illustrations use the print models, including the rear shell with the recessed DotDock symbol. With reduced motion enabled, the view starts fully open.

The static files in [site](site/) run without a build step. From the project root, run `python3 -m http.server 8000 --bind 127.0.0.1 --directory site` and open `http://127.0.0.1:8000/`. GitHub Pages serves the root of the `gh-pages` branch. The site includes local [Noto Sans subsets](site/assets/OFL.txt) and the [reserved marks](site/assets/NOTICE.txt).

## Privacy and limitations

DotDock is an independent, experimental project. The Android app has no network permission and needs no API key. ChatGPT handles sign-in, networking and the conversation. The clock works without the permissions below.

- **Notification access** gives broad visibility. DotDock filters for ongoing ChatGPT calls and stores the name and a small avatar image locally for each profile. The name also appears in Android launcher shortcuts.
- **Accessibility** can read and control windows. DotDock looks for the Dot header and a single labeled call button in ChatGPT. It keeps the clock visible while starting a call. A tap dismisses the temporary clock. Changes to ChatGPT’s layout or labels can interrupt dialing.
- **Microphone access** lets DotDock learn a name and listen while the unlocked clock is in front. It saves acoustic features locally and discards the recordings. A similar sound or another speaker can trigger a call. You have a short window to cancel.

See the [Android implementation and tests](android/README.md) for details.

## Licensing

Copyright © 2027 Maurizio Mangione AKA Granze.

| Material | Terms |
| --- | --- |
| Software, tests, build scripts, FreeCAD macro, plate generator and documentation | [MIT License](LICENSE) |
| Enclosure geometry and CAD, STEP, STL and 3MF models | [CC BY 4.0](hardware/pixel-3a/CC-BY-4.0.txt) · [How to give credit](hardware/pixel-3a/README.md#licensing) |
| DotDock logo, wordmark and app icon in any format | [All rights reserved](brand/NOTICE.txt) |

The logo reservation applies wherever the marks appear, including Android resources and illustrations. Third-party material remains subject to its own terms.
