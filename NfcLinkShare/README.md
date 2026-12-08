# NFC Link Share (Android)

Turns your Android phone into an NFC tag that holds a link. Tap it to another phone and the link opens there.

## How to build
1. Unzip, then in Android Studio: **File → Open** → pick the `NfcLinkShare` folder.
2. Let Gradle sync (Android Studio downloads Gradle/SDK the first time).
3. Plug in your phone (Developer options → USB debugging on) and press **Run ▶**.
   Or **Build → Build App Bundle(s)/APK(s) → Build APK(s)** to get an APK.

## How to use
1. Open the app. It checks whether your phone has NFC and can act as a tag, and asks you to turn NFC on if it's off.
2. Type your link and press **Save link**.
3. Keep your screen ON and unlocked, and hold the back of your phone to the back of another phone.
   The other phone reads the link and opens it in its browser. The app doesn't have to be open.

## Notes
- The sending phone must be Android with NFC + Host Card Emulation (almost all NFC Android phones have it).
- The receiving phone needs NFC switched on. Android phones open the link reliably; iPhones are hit-or-miss
  when reading a phone (instead of a real sticker/card).
- Use the "Share link on tap" switch to pause sharing.
- How it works: `LinkHceService` emulates an NFC Forum Type 4 Tag (AID `D2760000850101`) with a single
  NDEF URI record, the same format as a real NFC sticker.
