# Gym

*[Deutsch](README.de.md)*

![Gym on three phones: next workout, workout in progress, calendar with chart](docs/images/hero-en.jpg)

*Screenshots with made-up data.*

A workout app for Android, in English and German. No account, no ads, and your data is stored on your phone only.

- **Suggested plan** based on your goal, experience, training days, equipment and complaints, or your own plans and workouts
- **Log your workout** with your numbers from last time and a rest timer that alerts you even when the screen is locked
- **Several gyms**, each with its own equipment, weight steps and seat settings
- **History** with a calendar, charts, records and suggestions for when to add weight
- **Reports** by week, month and quarter, with up to three tips that show the numbers behind them
- **Food diary** with 7,000 foods, a barcode scanner, your own meals and, if you like, estimates from a photo
- **Samsung Health** for steps, sleep and weight, plus workouts, heart rate and more if you have a Samsung watch
- **Share plans** as a file or QR code, with missing equipment swapped for what your gym has
- **AI suggestions** for your plan and targets, if you like. Nothing changes until you confirm it
- **Export** as a text file, for example to ask an AI chat about your training
- **Widgets and reminders** for food, steps, workouts and the weekly report
- **Backup** to a file, for example when you change phones

## Install

You need a phone with Android 9 or later. Open this page on the phone itself.

1. Open the [latest version](https://github.com/AnesKuki/gymapp/releases/latest) and tap the `gym-….apk` file under "Assets".
2. Open the downloaded file. If Android asks whether your browser may install apps, allow it, go back and tap "Install".
3. Open "Gym" and answer a few questions. You'll get your first suggested plan at the end.

**Not working?**

- **Samsung blocks the installation:** Turn the protection off briefly under Settings > Security and privacy > Auto Blocker. **Turn it back on afterwards.**
- **Google Play Protect shows a warning:** It doesn't know the app because it isn't from the Play Store. Only download it from this page.
- **"App not installed":** Your phone probably has a test version with a different signature. Save a backup in it first, see below, and only then delete it.

## Update

Download the latest version the same way and install it over the old one. **Don't delete the old app first**, or you'll lose your data. The app doesn't update itself.

## Backup

Settings > Backup saves everything to a file. It isn't encrypted and contains details such as height, weight and complaints, so don't pass it on. On a new phone, tap "Restore backup" on the very first page.

## How it's built

- **Kotlin and Jetpack Compose**, with Room for storage. Everything works offline except looking up a new barcode, estimating a photo and asking for AI suggestions.
- **Two modules:** `domain` holds the rules for plans, records and weight suggestions in plain Kotlin, `app` holds the interface, database and Android parts.
- **Automated tests** for the rules, database updates, backup and main pages. Each release is tested, built and signed by GitHub Actions.

To build it yourself, you need JDK 21 and the Android SDK:

```
./gradlew test lint assembleDebug
```

The [requirements](SPEC.md), [decisions](docs/adr) and code comments are in German.

## Good to know

- **What leaves your phone:** The first scan of a product sends its barcode to [Open Food Facts](https://world.openfoodfacts.org). Google's scanner keeps the pictures on the phone but reports device and usage details to Google. Food photos and the data you pick for AI suggestions go to Google only when you send them and only if you've entered your own key for the Gemini API. That is optional, for adults only and billed to your Google account.
- The app doesn't give medical advice. See a doctor if you have pain or a medical condition.
- [MIT License](LICENSE). Font, exercises, food data and libraries: [sources and licenses](NOTICE.md) (in German).

Built with AI
