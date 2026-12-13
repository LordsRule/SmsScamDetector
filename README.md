# SMS Scam Detector

An Android app that checks every new SMS for scam signs and explains why a message looks risky.
Everything runs on the phone. There is no internet permission and no server.

Package `com.project.smsscamdetector` - Kotlin - XML layouts with View Binding - Room - min SDK 26, target SDK 34

## What it does

- Scans each incoming SMS in the background and saves the result in a local database.
- Shows a level for every message: **Safe**, **Be careful** or **Likely scam**, with a score out of 100 and a list of reasons.
- Shows a notification when a message is not Safe.
- Makes links harmless: they are shown as `hxxps://site[.]com`, cannot be tapped, and open only as plain text after a warning.
- Lets you paste a message, share it from another app, or pick text from any app and check it.
- Keeps a history with filters, swipe-to-delete with undo, and "Mark as safe" when a result is wrong.
- English and Hindi screens (language switch on the home screen), light and dark theme.

## How a message is judged

Hand-written rules add points. The total is capped at 100.

| Score | Level |
|---|---|
| 0 - 29 | Safe |
| 30 - 59 | Be careful |
| 60 - 100 | Likely scam |

Examples of what adds points: a link (+15), a suspicious link such as a shortener or a risky domain (+25), a bank or KYC request (+20), a request for OTP, PIN or password (+30), urgent or threatening words (+15), prize or lottery wording (+20), pretending to be an electricity, challan or FASTag notice (+20), easy-money offers (+20), and a demand together with a deadline (+15).
Messages from known official domains are not marked as suspicious, and sentences such as "do not share your OTP" are ignored.
Hinglish phrases such as "otp bata do" are covered.

All points are constants at the top of `detector/ScamRules.kt`. The level limits are in `detector/RiskScorer.kt`.

## Build and run
1. Install JDK 17 (JDK 21 also works) and the Android SDK. Very new Java versions (we saw the build fail on Java 25 and 27) do not work with Gradle 8.7.
2. Open the project folder in Android Studio and let Gradle sync. Set Gradle JDK to 17 if Studio asks.
3. Create `local.properties` with your SDK path if Studio did not: `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`
4. Run on a phone or emulator and allow the SMS and notification permissions.

Command line: `./gradlew testDebugUnitTest assembleDebug` (Windows: `.\gradlew.bat ...`).
The APK is created in `app/build/outputs/apk/debug/`.

Pinned versions: AGP 8.5.2, Kotlin 1.9.24, KSP 1.9.24-1.0.20. If you change Kotlin, change KSP to match.

## Try it

- Open **Check a message** and tap **Try a sample message** to cycle through 14 built-in test messages.
- Send a real SMS to the phone. It must be a normal SMS: RCS chat messages, WhatsApp and Telegram are not SMS, so the app cannot see them.
- Emulator: `adb emu sms send 5551234 "Your bank account will be blocked today. Verify now: https://secure-bank-verify.example.test/login"`

## Tests

`app/src/test/.../ScamEngineTest.kt` has 15 unit tests: the sample messages, Indian scam patterns, genuine messages staying Safe, the 100 cap, link handling, saving and reading reasons, and "Mark as safe". Run them with `./gradlew testDebugUnitTest`.

## Project layout

```
detector/   the scam logic: ScamEngine, ScamRules, RiskScorer, UrlExtractor, LinkProtector, Samples
receiver/   SmsReceiver (incoming SMS) and NotificationHelper
data/       Room database: ScanResult, ScanDao, AppDatabase, ScanManager
ui/         screens: Scanner, Warning (result), Details, Protected viewer, History, and small helpers
util/       Prefs (saved settings)
res/        layouts, strings (English in values/, Hindi in values-hi/), themes, icons
```

## Permissions and privacy

- `RECEIVE_SMS`: to see new messages as they arrive.
- `POST_NOTIFICATIONS`: to show warnings.
- No `READ_SMS` (the inbox is never read), no internet, no data leaves the phone.

## Limits

- Rule-based: some scams are missed and some safe messages are flagged. The scores are tuned by testing and are estimates.
- It scans a copy of each new SMS. It cannot block, delete or change messages in the normal SMS app.
- RCS chat messages and other messaging apps are not scanned.
- Link protection works only inside this app.
- Google Play restricts SMS permissions, so this is a sideloaded prototype.
- Some phone makers (Xiaomi, Oppo, Vivo, Realme) stop background apps. Allow auto-start and unrestricted battery use for the app.
- Reasons are shown in Hindi, but phrases quoted from the SMS stay as they were written.

## Before sharing the project

Do not share `local.properties` (your SDK path) or the `org.gradle.java.home` line in `gradle.properties` (your JDK path). Remove the `build` folders.

## Credits and licence

Code is MIT licensed (see [LICENSE](LICENSE)). Datasets and credits are in [ml/DATASETS.md](ml/DATASETS.md).
