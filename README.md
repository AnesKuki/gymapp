# Gym

*[Deutsch](README.de.md)*

![Gym on three phones: next workout, workout in progress, calendar with chart](docs/images/hero-en.jpg)

A workout app for Android, in English and German. No account, no ads, and all your data stays on your phone.

- **Suggested plan** based on your goal, experience, training days, equipment and complaints, or your own plans and workouts
- **Log your workout** with your numbers from last time and a rest timer that alerts you even when the screen is locked
- **Several gyms**, each with its own equipment, weight steps and seat settings
- **History** with a calendar, charts, records and suggestions for when to add weight
- **Backup** to a file, for example when you change phones

<p>
  <img src="docs/images/today.jpg" width="32%" alt="Today: the next workout">
  <img src="docs/images/workout.jpg" width="32%" alt="Workout with a suggestion to add weight">
  <img src="docs/images/calendar.jpg" width="32%" alt="Calendar with all workouts and a chart">
</p>

*Screenshots with made-up data.*

The app isn't finished yet: food, reports and syncing with Samsung Health are still to come.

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

- **Kotlin and Jetpack Compose**, with Room for storage. It works offline.
- **Two modules:** `domain` holds the rules for plans, records and weight suggestions in plain Kotlin, `app` holds the interface, database and Android parts.
- **Automated tests** for the rules, database updates, backup and main pages. Each release is tested, built and signed by GitHub Actions.

To build it yourself, you need JDK 21 and the Android SDK:

```
./gradlew test lint assembleDebug
```

The [requirements](SPEC.md), [decisions](docs/adr) and code comments are in German.

## Good to know

- The app doesn't give medical advice. See a doctor if you have pain or a medical condition.
- [MIT License](LICENSE). Font, exercises and libraries: [sources and licenses](NOTICE.md) (in German).

Built with AI
