# Campus Facility Booking

An Android application for reserving campus rooms and managing facility requests at President University, built as a Mobile Application Development final project using **Java**, **XML**, and **Firebase Firestore**.

---

## Features

- **Student Authentication & Persistent Session** — Account registration and login backed by Cloud Firestore (Student ID/email authentication, username and 8-character password validation), plus a 24-hour *"Stay logged in"* session handled with `SharedPreferences`.
- **12 Campus Facilities** — Browse and book from 12 available rooms: `A424`, `B104`, `B208`, `B311`, `B409`, `C202`, `Charles Himawan Auditorium`, `D101`, `Fablab`, `GINZA 101`, `LABA215`, and `Theater 3`.
- **Time-First Session Booking** — Supports `Morning`, `Afternoon`, `Evening`, `Half Day`, and `Full Day` sessions with 15-minute start intervals up to 21:00 and durations up to 840 minutes.
- **Clash Prevention** — Checks existing reservations against the selected room, date, and time slot to prevent double bookings before submission.
- **Account-Linked Booking Form** — Automatically locks the borrower name to the currently signed-in student account.
- **User-Scoped Booking History** — View personal booking records along with live status badges.
- **Admin Management** — Dedicated admin screen to review incoming booking requests and approve or reject reservations.
- **Custom Confirmation Dialogs** — Clean confirmation prompts including a custom logout dialog (`dialog_logout_confirm.xml`).

---

## Tech Stack

- **Language:** Java
- **UI:** XML Layouts & Android Intents (English UI, Navy & Royal Blue theme: `#1E3369`, `#3B82F6`, `#DBEAFE`)
- **Local Session Storage:** `SharedPreferences`
- **Backend & Database:** Firebase Cloud Firestore
- **IDE & Platform:** Android Studio, Android 7.0+ (API 24+)
- **Package Name:** `com.example.campusfacilitybooking`

---

## App Screens & Structure

### Activities & Core Classes
| File | Description |
| --- | --- |
| `MainActivity.java` | Student login screen and session entry point |
| `RegisterActivity.java` | New student account registration |
| `BookingActivity.java` | Scrollable facility booking form with date, session, and duration controls |
| `BookingResult.java` | Booking confirmation and reservation summary |
| `HistoryActivity.java` | User-scoped booking history list |
| `AdminBookingActivity.java` | Admin interface for approving or rejecting requests |
| `FirestoreHelper.java` | Centralized Firestore queries for authentication, booking creation, history, and clash checks |
| `BookingItem.java` | Data model for reservation records |

### Key XML Layouts
- `activity_main.xml` — Login layout
- `activity_booking.xml` — Facility booking form
- `activity_booking_result.xml` — Reservation confirmation view
- `activity_history.xml` & `item_booking_history.xml` — History list and item card
- `activity_admin_booking.xml` — Admin management view
- `dialog_logout_confirm.xml` — Custom logout confirmation dialog

---

## Firestore Database Schema

The app uses two main collections in Cloud Firestore:

- **`users`** — Stores registered account information (Student ID/email, username, and authentication details).
- **`bookings`** — Stores facility reservation records including borrower, purpose, room, date, session, start time, duration, and booking status.

---

## Getting Started

### Prerequisites
- Android Studio
- An Android emulator or physical device running **Android 7.0 (API 24)** or later
- Active internet connection (required for Firebase Firestore)

### Installation & Setup
1. **Clone the repository**
   ```bash
   git clone [https://github.com/jjiyyaaa/Campus-Facility-Booking.git](https://github.com/jjiyyaaa/Campus-Facility-Booking.git)
   ```
2. **Open the project in Android Studio** and wait for Gradle sync to complete.
3. **Configure Firebase Firestore**
   - Create or link your Firebase project in the Firebase Console and enable **Cloud Firestore**.
   - Download your own `google-services.json` and place it inside the `app/` directory (avoid committing private API keys to a public repository).
4. **Run the app**
   - Select your connected device or emulator (API 24+) and click **Run**.
   - Register a student account to test facility booking, clash prevention, and booking history.

---

## Team

Developed for the **Mobile Application Development** final project at President University:

- **Ghaziya Manna Putri Iwadani** (`@jjiyyaaa`)
- **Armevya Az Zahkhro**
- **Eprilvia**

---

## Repository

`https://github.com/jjiyyaaa/Campus-Facility-Booking`
