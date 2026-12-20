# STUDYFLOW

**Study smarter. Stay organized.**

STUDYFLOW is an offline-first Android study planner built with Kotlin, Jetpack Compose and Material 3. It helps students organize subjects, assignments, exams and weekly study sessions in one place.

## Features

- **Subjects:** organize school subjects, choose colors and keep notes.
- **Assignments:** record homework, due dates, details and priority; mark work complete.
- **Exams:** track examination dates and times, with revision topics and completion tracking.
- **Weekly planner:** schedule recurring study sessions and mark them complete.
- **Progress:** review assignment completion, revision progress and recent study activity.
- **Reminders:** optional on-device notifications for assignment deadlines, exams and study sessions.
- **Backup and restore:** export your data as a JSON file and restore it later.
- **Appearance:** system, light or dark theme, with glass or solid surfaces.

## Privacy and offline use

STUDYFLOW does not require an account. Its current Android manifest does not request internet access, and the app is designed to keep its working data on the device. Notifications are generated locally. Backups are created only when you choose to export them.

Read [PRIVACY.md](PRIVACY.md) for details.

## Download

There is not yet an official store release. Install links and verified release notes will be added here when a version is published.

The repository's GitHub Actions workflow currently produces a **debug APK artifact** for testing. It is not a signed production release.

## Build from source

The Android project is in `studyflow-new/`.

Requirements:
- Android Studio with a compatible Android Gradle Plugin 8.7.3 setup
- JDK 17
- Android SDK Platform 35

Open `studyflow-new/` in Android Studio and let Gradle sync before building.

A Gradle Wrapper is not currently included. A reproducible wrapper-based build and F-Droid packaging setup are still being prepared.

## License

The STUDYFLOW source code is licensed under the Apache License 2.0. See [LICENSE](LICENSE).

Third-party components and assets retain their own licenses. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md); the bundled asset notices must be completed before distribution.

## Project status

STUDYFLOW is under active development. Features, compatibility and release details may change. Please report issues through [GitHub Issues](https://github.com/tkrx200/STUDYFLOW/issues).
