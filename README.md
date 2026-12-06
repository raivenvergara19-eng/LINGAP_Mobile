# LINGAP_Mobile

# LINGAP Staff Portal (Android, XML + Kotlin)

Front-end prototype of the counselor mobile app of **LINGAP** (Learner Intake and Needs-based
Guidance Appointment Platform), OCPS, PUP Senior High School. Built from the Figma screens and the
Final Exam instructions (XML layouts, `LinearLayout`, `findViewById`, `setOnClickListener`, IPO model).
All data is mock/in-memory (no database, no network).

## Open and run
1. Android Studio (Koala or newer) -> **Open** -> select this folder, wait for Gradle sync.
2. Pick an emulator or a phone (Android 7.0 / API 24+) and press **Run**.

## Mock sign-in
| Field | Value |
|---|---|
| Staff email | `counselor@pup.edu.ph` (pre-filled) |
| Password | `Lingap@2026` |

5 wrong passwords lock the account until the app is restarted (rule from the proposal).

## Screens (from Figma)
Splash (tap or swipe up) -> Login -> Main with 4 tabs: Overview, Schedule, Availability, Updates.
Both logos are used: PUP seal + LINGAP logo (splash, login, header; LINGAP logo is also the app icon).

## Three functional features (Input - Process - Output)
| Feature | Input | Process (Kotlin) | Output |
|---|---|---|---|
| 1. Staff sign-in | Email, password (2 EditText) | `AuthValidator.validate`, `MockRepository.authenticate`, attempt counter | Error message, or Main screen |
| 2. Set availability | Tap one of 4 status buttons | `MockRepository.currentStatus` updated | "Current status" text, highlighted button, toast |
| 3. Create announcement | Title, message (2 EditText), audience (Spinner) | `AnnouncementLogic.validate`, `MockRepository.addAnnouncement` | New card in Updates, Overview "Updates" counter, toast |

Dynamic output also on Overview: greeting by time of day, today's date, session count, first
appointment time, pending count, and appointment details when a card is tapped.

## Structure
```
app/src/main/java/ph/edu/pup/lingap/staff/
  SplashActivity / LoginActivity / MainActivity
  model/Models.kt              data classes + enums
  data/MockRepository.kt       mock data (replaces the backend)
  logic/                       AuthValidator, ScheduleLogic, AnnouncementLogic
app/src/main/res/layout/       activity_*, pane_* (tabs), item_*, dialog_*
```

## Notes
* Only change from the Figma: the "Create announcement" form (title/message/audience) did not
  have a design, so it is a simple dialog in the same style.
* Font is the Android default (Roboto); the Figma uses a similar sans-serif.
* Remember to acknowledge any external or AI-assisted code in your documentation, as the exam requires.


## Roles (all six from the web system)

The app ships with **no sample records** (no students, requests, appointments, announcements or referrals). Only four prototype sign-ins exist; password for all is `Lingap@2026`. Data is in memory and resets when the app closes.

| Email | Role | Tabs |
|---|---|---|
| admin@pup.edu.ph | System Admin | Overview, Accounts (new / reset / disable), Students (add record), Audit, Settings |
| frontdesk@pup.edu.ph | Front Desk | Overview, Requests (log walk-in/SINTA, assign by rotation), Referrals, Counselors |
| chief@pup.edu.ph | Chief Counselor | Approvals, Rotation, Reports, Updates |
| counselor@pup.edu.ph | Counselor (Figma screens) | Overview, Schedule, Availability, Updates |

Class Adviser and Student accounts are created by the System Admin, as on the website:
1. Sign in as admin. On **Students**, tap **+ Add student**.
2. On **Accounts**, tap **+ New account**. Choose role Student (pick the record) or Class Adviser (enter the advisory section, e.g. the same section as the student).
3. Sign out and sign in with the new account.

Workflow: a Student or Front Desk request is assigned by the Front Desk, approved by the Chief Counselor, and then appears on the Counselor's schedule and the Student's overview. Counselors are the active counselor accounts, so a new counselor account joins the rotation automatically.

Only the Counselor role has Figma screens. The other roles reuse the same header, cards, chips, dialogs and tab bar, but their layouts are my own extrapolation.

Code: `ShellActivity` (shared header/tabs/dialog builders), one activity per role, `data/RoleRepository.kt` (in-memory store), `logic/RoleLogic.kt` (rotation, validation, reports).
