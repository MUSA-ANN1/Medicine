# Medicine App: Idea and Roadmap

Status: **started.** The new patient address is generated in the app (Phase 1). Doctor sign-in and saving to Firestore are written but need the console setup in section 8 and a real test.

This is a competition project. The owner has confirmed they have permission to store health data (December 2026).

## 1. The idea

A digital replacement for the paper prescription.

- A patient visits a hospital. The doctor, instead of writing on paper, enters the patient's data and the prescribed medicines into the app.
- The system generates a **patient address**, a unique code like a MAC/IP address. It identifies the patient and links to their prescriptions.
- The patient can **log in with that address** and see which medicines they must buy.
- The patient can **look up pharmacies and compare prices** for those medicines. This is **optional**.
- The patient doesn't even need to open the app: at the pharmacy they **give their address** and the pharmacist looks up the prescription and hands over the medicine.
- Lost paper stops being a problem, because the prescription lives on the server.

### Five user roles

| Role | What they can do |
|---|---|
| **Doctor** | Reads and writes medicines for a patient, reads that patient's full history, and sees which pharmacies have the medicines so they can tell patients who don't use the app |
| **Pharmacy** | Adds, edits and deletes its own products (price, stock); types a patient's address, sees what was prescribed and hands it over |
| **Owner** (`ultra` in Firebase) | One person. Creates, removes and restores pharmacies and admins, and sees totals for the whole app |
| **Admin** | Like HR: approves and removes their own doctors, unlinks patients, sees analytics |
| **User (patient)** | Sees what the doctor prescribed, which pharmacy has each medicine and at what price, and their own medicine history |

One account can have several roles.

### Build order for the roles

- [x] 1. Pharmacy: products, prices and stock (`PharmacyActivity`; tried with a real login)
- [x] 2. Doctor: open a patient by address, full history, add a prescription to an existing patient, pharmacies that have the medicine (tried with a real login)
- [x] 3. Pharmacy: look up an address and mark medicines as given (`HandoverActivity`; tried with a real login)
- [x] 4. User: sign up, link the account to an address, prescriptions, history, prices (`UserActivity`; tried with a real sign-up)
- [x] 5. Admin: approve and remove doctors, unlink patients, analytics (`AdminActivity`); owner: create and remove pharmacies and admins (`UltraActivity`). Tried with a real login

Chosen methods:

- **Adding a pharmacy or admin:** the owner creates the account with an email and password and passes them on; they only log in.
- **Adding a doctor:** the doctor signs up in the app and an admin approves them, which makes that admin the only one who can remove them. If an admin is removed, their doctors keep working and any admin can manage them. Removing a doctor takes away their access. The ultra admin can only be set in the Firebase console, by account ID rather than email, because emails are not verified. Emails are not verified, so the admin must check who a person is before approving them.
- **Analytics:** counted from `stats/{type}/events`, which say who did something and when but not to which patient, so admins cannot read patient data. Counting started with step 5; earlier patients and prescriptions are not included.
- **Linking a patient's account:** the user enters their address, PIN and birth date once. The server checks all three, and the first account to link an address keeps it; only an admin can unlink it.
- **Handing over medicine:** each medicine is given in full, once, by one pharmacy. The record can't be changed or undone from the app. When the last medicine is given, the prescription's `status` becomes `done`. Giving a medicine does not lower the pharmacy's stock yet.
- **PIN:** six random digits, shown once to the doctor when the patient is registered. Nobody can read it afterwards. "Täze PIN" on the patient's page (doctor or patient) replaces it. Patients registered before PINs existed need one before a pharmacy can open them.
- **Attempt limit:** the server saves and counts each guess before it can be used. After five, the next is refused for an hour. Pharmacies are counted separately; all accounts trying to link share one count per address, so someone who knows an address can block linking for a while, but not reach any data.
- **What a pharmacy sees:** only the name and unfinished prescriptions, for one hour after entering the PIN. The rules refuse the birth date, place and finished prescriptions.
- **Passwords:** everyone can change their own (the old one is asked for) or get a reset email from the login screen. The email only arrives if the account uses a real address.
- **Patient history:** any approved doctor can open it, but only by typing the address.

## 2. Where the code is today

> `id()` has since been replaced by `PatientAddress.java`. This section explains why.

`DermanFragment.java` lines 211-227, `id(ady, doglan, welayat, saher)`, built the address as:

`initials of 3 name parts + birth day + birth month + age + gender code + first letter of province + first letter of city`

**Does this work as a real patient address? No, not as it is.** It's a good starting idea but has these problems:

| Problem | Why it matters |
|---|---|
| Not unique | Two people with the same initials, birthday, age, gender and city get the **same** address. Prescriptions would mix. |
| Changes over time | It contains age, so the address changes every year. An old address would stop working. |
| Leaks personal data | Anyone can read the initials, birthday, gender and city from the address. Medical data is sensitive. |
| Guessable | Anyone who knows basic facts about a person can guess it and see their medicines. |
| No error detection | A typo in one character points to a different or nonexistent patient, with no warning. |
| Can crash | `charAt(0)` and `AFA[1]`/`AFA[2]` fail on short or empty names. A name with fewer than 3 parts crashes it. |
| Only on the phone | It's generated in the app, so no central place guarantees uniqueness. |
| Uses deprecated `Date` | `date.getYear()` should be `java.time`. |

## 3. Better address design (options)

The address should be **random, permanent, anonymous and checkable**. Personal data stays in the database, not in the code.

| Option | Example | Good | Bad |
|---|---|---|---|
| A. Random ID with check digit (**recommended**) | `MD-2345-6789-F` | Unique, permanent, anonymous, typo detection, easy to say aloud | Needs a server to guarantee uniqueness |
| B. Structured but safe | `TKM-AS-2026-0001-7` (region, city, year, serial, check) | Readable, some meaning (region) | Counters need a central server, and it leaks region and year |
| C. UUID | `3f2b...` | Trivially unique | Too long to type or say at a pharmacy |
| D. Keep the current format and add random suffix | `ABC1203-M-AS-9Q4X` | Keeps your original idea | Still leaks personal data |

**Recommendation: A.** A readable alphabet (no `0/O`, `1/I/L`), grouped in blocks of 4, with a check character. The server generates it, and the patient's real data (name, birth date and so on) is stored separately and linked to it.
The "like a MAC or IP address" feel is kept by the fixed format and grouping.

## 4. Security and privacy (must be designed early)

Medical data is sensitive, and a bare address can be guessed or overheard at a counter. Methods, from simplest to strongest:

1. **Address plus PIN.** The patient sets a 4-6 digit PIN. Simple, works offline at the counter.
2. **Address plus one-time code (SMS or app).** The pharmacy enters the address and the patient confirms a code on their phone. Strong, needs a phone number.
3. **QR code.** The patient shows a QR in the app or on a printed slip. The pharmacist scans it. Fast and avoids spoken addresses.
4. **Pharmacy sees only what it needs.** Only active prescriptions, not full history.
5. **Audit log.** Record who looked up which address and when.
6. **Rate limiting and lockout** against address guessing.
7. Doctors, pharmacies and patients have separate accounts and permissions (role-based access).

Legal check: handling health data usually falls under local data-protection and medical-privacy rules. Confirm the rules for your country before any real patient data is used. For the thesis or demo stage use fake data only.

## 5. Technology options

The project already includes Firebase (`firebase-database`, `google-services`).

| Approach | Good | Bad |
|---|---|---|
| **Firebase** (Auth + Firestore) | Already in the project, fast start, free tier, real-time | Security rules must be written carefully, vendor lock-in |
| **Own backend** (Spring Boot or Node + PostgreSQL) | Full control, easier audits and uniqueness guarantees | More work and hosting cost |

**Recommendation:** start on Firebase (Auth for logins, Firestore for data, security rules per role) to validate the idea quickly. Move to an own backend only if real deployment demands it.

Notes: Firestore (not the old Realtime Database) fits this data better. Patient-address uniqueness can be enforced with a transaction or Cloud Function.

## 6. Roadmap

### Phase 0: Foundation (1-2 weeks)
- [x] Decide address format: option A, `MD-XXXX-XXXX-C` (spec in `PatientAddress.java`)
- [x] Decide backend: Firebase (Auth + Firestore)
- [ ] Draw the data model: Patient, Doctor, Pharmacy, Prescription, PrescriptionItem, Medicine, PriceListing
- [ ] Screen list per role, based on existing UI

### Phase 1: Accounts and patient address (2-3 weeks)
- [ ] Sign-in for the three roles (the existing `login.java` is the start)
- [ ] Doctor registers a patient; server generates the address with check character
- [x] Replace `id()` in `DermanFragment` with the new generator; add unit tests (uniqueness, check character, bad input)
- [x] Have the server confirm uniqueness when the patient is saved (`PrescriptionStore.java`; not yet tested against the live database)
- [ ] Patient login with address plus PIN

### Phase 2: Prescriptions, the core (3-4 weeks)
- [ ] Doctor creates a prescription: medicines, dose, duration, notes
- [ ] Medicine catalog (searchable list)
- [ ] Patient sees active and past prescriptions (existing `HistoryFragment` fits here)
- [ ] Prescription status: active, dispensed, expired

### Phase 3: Pharmacy side (2-3 weeks)
- [x] Pharmacy looks up a prescription by address plus PIN
- [x] Mark items dispensed (prevents reuse of the same prescription)
- [x] Pharmacy manages its medicine prices and stock
- [ ] QR code for the patient

### Phase 4: Optional patient features (2-3 weeks)
- [ ] Compare pharmacy prices for the patient's medicines
- [ ] Pharmacy list with map and distance
- [ ] Reminders (when to take medicine, when a prescription expires)
- [ ] Opt-in switch: patients who don't want to browse can ignore all of this

### Phase 5: Security hardening and release (2-4 weeks)
- [ ] Security rules and role permissions reviewed
- [ ] Audit log
- [x] Lockout after failed attempts (`tries` in `firestore.rules`)
- [ ] Testing with fake data and real users (a doctor, a pharmacist, a patient)
- [x] Permission to store health data (confirmed by the owner)
- [ ] Pilot with one hospital and a few pharmacies

## 7. Open questions

- Which country or region first? (affects law, language, medicine catalog)
- Who registers doctors and pharmacies? (admin approval is needed so nobody can fake a doctor)
- Does the patient need a phone number or email, or only the address?
- Can a pharmacist partially dispense a prescription?
- Where does the medicine catalog and price data come from (manual entry, pharmacy upload, official list)?
- Language of the UI (Turkmen, Russian, English)?

## 8. Firebase setup (console steps)

Use fake patients only until the rules are tested.

Project: `esaglyk` (free Spark plan). The app was moved here from `taslama-66736`.

- [x] Firestore database, production mode, `asia-south1` (Mumbai)
- [x] `firestore.rules` published; reads and writes without sign-in are refused. After changing the file, publish it again under **Firestore > Rules**.
- [x] Email/Password sign-in enabled
- [x] Android app registered, `app/google-services.json` replaced
- [x] First account created and given the roles doctor, pharmacy and admin
- [ ] Log in on a phone, add a fake patient and check it appears under `patients`

To set the owner: copy the account's User UID from **Authentication > Users**, then in **Firestore > Data > roles** set the boolean field `ultra` to `true` in the document with that ID. They log in under **Lukman** with **Administrator** ticked and get their own screen. Everything else is done in the app. The user role needs no record.

Data: `pharmacies/{uid}` holds a pharmacy's name, place and phone; `products/{id}` holds its medicines (price in teňňe, 1 TMT = 100). `patients/{address}` holds the personal details; `patients/{address}/prescriptions/{id}` holds the medicines and status; `patients/{address}/given/{prescriptionId_position}` records which pharmacy handed over a medicine and when; `links/{address}` holds the ID of the patient's own account; `pins/{address}` holds the PIN, `cards/{address}` the name for pharmacies, `tries/{address}/by/{who}` the counted guesses and `access/{address}/pharmacies/{uid}` when a pharmacy entered the right PIN; `requests/{uid}` holds doctors waiting for approval. Prescriptions sit inside the patient so that nobody can list them without knowing the address.
Note: anyone can still create an account through Firebase's public API, but an account without a `roles` document can only see pharmacies and products, and a patient it is linked to.
