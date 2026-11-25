# LinearSMS

A minimalist, local-first Android SMS client engineered as a modern replacement for the retiring Microsoft SMS Organizer. Built with Kotlin and Jetpack Compose, it combines a high-contrast, dark-mode Linear-inspired UI with automated inbox segregation and granular, silent filtering rules.

---

## Core Features

* **Linear-Inspired Minimalist UI:** Pure black/obsidian surfaces, crisp monochromatic borders, high-contrast typography, and zero visual clutter.
* **2-Tab Automated Segregation:**
  * **Personal:** Isolates messages from standard 10-digit mobile numbers (`+91` / local) and saved contacts.
  * **Business / All:** Aggregates alphanumeric TRAI headers (e.g., `VM-HDFCBK`, `AD-ZOMATO`), short codes, and transactional alerts.
* **Gmail-Style Silent Filter Rules:**
  * Define custom rules in a local Room table based on exact Sender IDs/numbers or case-insensitive keywords/phrases in the message body.
  * Matched messages bypass the primary inbox (`isArchived = true`), remain in an `unread` state inside the **Archive / All** view, and suppress local push notifications (`NotificationManager` is bypassed).
* **100% Offline & Zero-Backend:** All SMS parsing, rule evaluation, and SQLite indexing occur on-device. No analytics, cloud sync, or external servers.
* **Migration Ready:** Directly queries Android's native `Telephony.Sms.CONTENT_URI` on first launch, seamlessly importing existing SMS history from Microsoft SMS Organizer or Google Messages without manual backups.

---

## Architecture & Tech Stack

* **Language:** Kotlin 2.0+ (Coroutines & Flow)
* **UI Framework:** Jetpack Compose (Material 3 customized for monochrome dark theme, `TabRow` + `HorizontalPager`)
* **Local Persistence:** Room Database (SQLite) with reactive `Flow` queries for instant UI updates
* **System Integration:**
  * `RoleManager` (`ROLE_SMS`) for Default SMS Handler registration
  * `BroadcastReceiver` (`SMS_DELIVER_ACTION`) for real-time incoming SMS interception and pre-notification rule evaluation
  * `ContentResolver` (`Telephony.Sms.CONTENT_URI`) for initial message sync and send/delete operations
  * `NotificationManager` for local, actionable notifications (with inline OTP copy)

### Data Flow (Incoming SMS)
1. `SmsReceiver` intercepts `SMS_DELIVER_ACTION`.
2. Sender ID and message body are evaluated against the Room `FilterRules` table (case-insensitive substring match + exact sender match).
3. SMS is persisted to the system `Telephony` provider and cached in the local Room `Messages` table with `category` (`PERSONAL` | `BUSINESS`) and `isArchived` flags.
4. If `isArchived == false`, `NotificationManager` dispatches a local notification; otherwise, the notification is suppressed silently.

---

## Required Manifest Components & Permissions

To qualify as an Android Default SMS App, `AndroidManifest.xml` must declare:
* **Permissions:** `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CONTACTS`, `POST_NOTIFICATIONS` (Android 13+).
* **Components:**
  1. `BroadcastReceiver` with `android.permission.BROADCAST_SMS` and `SMS_DELIVER_ACTION`.
  2. `BroadcastReceiver` with `android.permission.BROADCAST_WAP_PUSH` and `WAP_PUSH_DELIVER_ACTION`.
  3. `Activity` handling `ACTION_SEND` / `ACTION_SENDTO` (`sms:`, `smsto:`, `mms:`, `mmsto:`).
  4. `Service` with `android.permission.SEND_RESPOND_VIA_MESSAGE` for quick-reply actions.

---

## Static Analysis & Code Quality (ESLint / React Doctor Equivalents)

For enforcing strict code hygiene, Compose performance rules, and bug detection in Kotlin:

1. **Detekt (`io.gitlab.arturbosch.detekt`):** The primary static code analysis tool for Kotlin (equivalent to ESLint). Enforces complexity thresholds, formatting, unused code detection, and Compose-specific rulesets (via `twitter/compose-rules` or `nl.littlerobots.vcu` / `detekt-compose`).
2. **Android Lint:** Built-in Gradle static analyzer (`./gradlew lint`) that catches Android-specific issues, missing permission checks, lifecycle leaks, and Jetpack Compose state/recomposition anti-patterns (analogous to React Doctor).
3. **ktlint:** Opinionated Kotlin linter and formatter for zero-config style consistency.

---

## Setup & Build

1. Clone the repository and open in **Android Studio** (Ladybug or newer).
2. Sync Gradle dependencies (Compose BOM, Room KSP, Detekt plugin).
3. Run static checks:
   ```bash
   ./gradlew detekt lint
   ```
4. Deploy to a physical Android device (`minSdk 26`, `targetSdk 35`) and accept the **Default SMS App** prompt via `RoleManager`.