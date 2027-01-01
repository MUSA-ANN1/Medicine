<p align="center">
  <img src="logo/eSaglyk-logo/app-icon-512.png" width="110" alt="eSaglyk icon">
</p>

<h1 align="center">eSaglyk</h1>

<p align="center">Your prescription is always with you.</p>

eSaglyk is an Android app that replaces paper prescriptions in Turkmenistan. A doctor writes a prescription in the app. The patient gets one permanent, anonymous address such as `MD-2345-6789-F` and a PIN. At any pharmacy, the address (or its QR code) and the PIN are enough to get the medicine. Paper can get lost; this can't.

This is a competition project. The app itself is in Turkmen.

## Screenshots

All names and addresses in the pictures are made up.

| Start | Doctor | Writing a prescription | Patient |
|---|---|---|---|
| <img src="docs/screenshots/start.png" width="190" alt="First page with the three roles"> | <img src="docs/screenshots/doctor.png" width="190" alt="A doctor's patients"> | <img src="docs/screenshots/prescription.png" width="190" alt="Prescription form"> | <img src="docs/screenshots/patient.png" width="190" alt="A patient's medicines"> |

| QR code | Comparing pharmacies | Giving a medicine | Pharmacies |
|---|---|---|---|
| <img src="docs/screenshots/qr.png" width="190" alt="QR code of the address"> | <img src="docs/screenshots/compare.png" width="190" alt="Price of the whole prescription"> | <img src="docs/screenshots/pharmacy.png" width="190" alt="Choosing the product to take from stock"> | <img src="docs/screenshots/pharmacies.png" width="190" alt="List of pharmacies"> |

## What each role can do

| Role | Features |
|---|---|
| **Doctor** | Registers patients, writes prescriptions with notes on how to take each medicine, cancels mistakes, sees a patient's history |
| **Patient** | Sees medicines and history, shows a QR code, compares pharmacy prices, calls a pharmacy or opens it on a map, sets reminders |
| **Pharmacy** | Manages products, prices and stock, opens a prescription with the address and PIN, hands over medicines |
| **Administrator** | Approves and removes doctors, unlinks patient accounts, sees totals |
| **Owner** | Creates, removes and restores pharmacies and administrators |

Everyone stays logged in until they log out.

## How patient data is protected

- The address is random and says nothing about the patient. A check character catches typing mistakes.
- The server checks every PIN. After five wrong ones, the next is refused for an hour.
- A pharmacy sees only the patient's name and unfinished prescriptions, for one hour after the PIN.
- The QR code holds only the address, never the PIN.
- Administrators and the owner see counts, not patients.
- All of this is enforced on the server by [firestore.rules](firestore.rules), not only in the app.

## Built with

Java, Android 7.0 or newer (API 24), Material Components, Firebase Authentication, Cloud Firestore and ZXing.

## Run it

1. Clone the project and open it in Android Studio.
2. Wait for Gradle to finish, connect a phone or start an emulator, and press **Run**.

Or build it in a terminal with JDK 17 or 21:

```bash
sh ./gradlew assembleDebug
```

To use your own Firebase project, replace `app/google-services.json`, turn on Email/Password sign-in, and publish `firestore.rules`. Section 8 of the [roadmap](docs/IDEA_AND_ROADMAP.md) has the steps.

## Tests

| Command | What it checks |
|---|---|
| `sh ./gradlew testDebugUnitTest` | The logic, without a phone |
| `sh ./gradlew connectedDebugAndroidTest` | The screens, on a phone or emulator |
| `python3 tools/rules_test.py` | The security rules, on your own computer |

With `python3 tools/local_firebase.py` running, the screen tests on an emulator also play the whole story with real logins: doctor, patient and pharmacy. Without it, that test is skipped. Both Python tools need Google's Firestore emulator; `tools/rules_test.py` says how to get it.

## Project structure

| Folder | Contents |
|---|---|
| `app/src/main` | The app |
| `app/src/test`, `app/src/androidTest` | Tests |
| `docs` | [Idea, decisions, data model and roadmap](docs/IDEA_AND_ROADMAP.md) |
| `logo` | Logo and animation |
| `tools` | Local Firebase and the security rule checks |

## Team

**TrioWeb**

- Musa Annagulyýew: app
- Suraý Annagulyýewa: design
- Ysmaýyl Mämmetgeldiýew: database
