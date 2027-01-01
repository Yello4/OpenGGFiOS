# OpenGGF on iPhone and iPad (unofficial, experimental)

This is an unsigned iOS build of OpenGGF for sideloading. You do **not** need a Mac or PC.
The app contains **no ROMs** — you use your own copies of Sonic 1, Sonic 2 or Sonic 3 & Knuckles.

Needs: iPhone or iPad with iOS 14 or newer (64-bit). You play with the on-screen touch controls.

## 1. Install the app

1. Open the [Releases page](https://github.com/Yello4/OpenGGFiOS/releases) and download **OpenGGF.ipa**
   from the newest `ios-v…` pre-release.
2. Install it with the sideloading app you already use:
   - **SideStore / AltStore:** My Apps → **+** → pick `OpenGGF.ipa`.
   - **Sideloadly** (on a friend's computer) or another signer: drag in `OpenGGF.ipa` and sign it with your Apple ID.
3. With a free Apple ID the app expires after 7 days: refresh it in SideStore/AltStore. Your games, saves and
   settings stay.
4. If iOS says "Untrusted Developer": Settings → General → VPN & Device Management → trust your Apple ID.

## 2. Add your games

You can do either of these:

- **In the app:** on the first-run screen (or Settings → games), tap **Locate a game** and pick your ROM file
  (`.gen`, `.md`, `.bin`, `.smd`, …) from the Files app, iCloud Drive or a USB stick. The app copies it into
  its own folder, so you can delete the original afterwards. **Scan a folder** copies every game in a folder.
- **With the Files app:** open Files → **On My iPhone** (or On My iPad) → **OpenGGF** and copy your ROMs into
  the `roms` folder. Then use **Locate a game** / **Scan a folder** in the app and pick them from there.

The OpenGGF folder in Files also holds `config.yaml`, `saves/`, `crash-reports/` and `log.txt`.

## 3. Touch controls

The engine draws the same on-screen controls as the Android app (the in-game help explains them too):

- **Steer:** press the pad on the left and slide. Keep holding to keep moving.
- **Jump:** tap the round up-arrow button with your other thumb.
- **Pause:** tap the pause button for **Resume**, **Settings** and **Main menu**. Control size, opacity,
  which side each control is on, and vibration are in the settings.
- **Rewind:** hold the double-arrow button when rewind is available.
- **Menus:** swipe across the game cards (or up and down a list), tap the centre card to open it, tap a row to
  select it and tap again (or the gold check) to confirm. Use the on-screen back arrow to go back
  (iPhone has no Back button, so the help text that mentions "Android Back" means the back arrow).

The game runs in landscape.

## 4. If something goes wrong

The app writes a log every time it runs:

1. Open Files → On My iPhone → **OpenGGF**.
2. Long-press **log.txt** → **Share** → send it (Messages, Mail, Discord, AirDrop, or attach it to a GitHub issue).
   `log-previous.txt` is the run before that — send it too if the app crashed and you reopened it.
3. If the app shows an "OpenGGF stopped" message, tap **Copy details** and paste that as well.
   Crash reports are also saved in the `crash-reports` folder.

## Known limits of this early build

- Experimental: built by CI from the `ios-port` branch, not an official OpenGGF release.
- No code mods, editors, online multiplayer or Discord on iOS (like Android, these are off).
- Touch only for now: controllers and keyboards are not hooked up yet, and there is no on-screen keyboard for typing text.
- Fonts for scripts that need OpenType shaping (e.g. Arabic, Hindi) may not show; Latin text uses the built-in pixel fonts.
- Keep the app in the foreground while playing; it pauses when you switch away.

## How it is built (for developers)

See [`ios/README.md`](../ios/README.md). In short: GitHub Actions on a macOS runner compiles the Java 25 engine
ahead-of-time for iOS arm64 with GraalVM 25.0.2 native-image and links it into a small Objective-C UIKit app
that provides OpenGL ES 3.0, touch, audio and the file picker.
