# Tidy SMS

<p align="center">
  <img src="art/logo.png" width="128" height="128" alt="Tidy SMS Logo" />
</p>

<p align="center">
  <b>Pure Signal. Zero Noise.</b><br/>
  <i>The distraction-free Android SMS client with intelligent folder sorting, silent filter rules, and 100% offline local privacy.</i>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-1.0.0-indigo.svg?style=flat-square" alt="Version 1.0.0" />
  <img src="https://img.shields.io/badge/Platform-Android_8.0+_(API_26+)-blue.svg?style=flat-square" alt="Platform Android 8.0+" />
  <img src="https://img.shields.io/badge/Language-Kotlin_2.0-purple.svg?style=flat-square" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/UI-Jetpack_Compose_Material_3-black.svg?style=flat-square" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Privacy-100%25_Offline_&_Local-emerald.svg?style=flat-square" alt="100% Offline" />
</p>

---

## 🌟 Overview

**Tidy SMS** is an open-source, local-first SMS application for Android engineered for speed, aesthetic clarity, and privacy. Inspired by the sleek, dark obsidian design language of modern developer tools, Tidy SMS cuts through notification noise with intelligent categorization, a WhatsApp-style conversation experience, and deep granular filtering rules that keep your notification shade silent and clean.

Every single byte of data stays on your device: no analytics, no third-party trackers, no cloud sync, and zero internet permissions.

---

## ✨ Key Features

### 🗂️ 1. Multi-Folder Smart Inbox
* **Personal:** Automatically separates conversations with contacts and standard 10-digit mobile numbers.
* **Banking:** Dedicated folder for transactional alerts, balance updates, and sensitive financial messages.
* **Business / All:** Gathers commercial traffic, delivery notifications, service alerts, and alphanumeric sender headers (e.g., `AD-HDFCBK`, `VM-GOOGLE`).
* **Custom Categories & Badges:** Create your own custom categories with personalized emoji badges and assign any conversation with a single tap.

### 🛡️ 2. Granular Silent Filtering Rules
* **Sender & Keyword Engine:** Create rules based on exact Sender IDs, partial handles, or case-insensitive keyword phrases in message bodies.
* **Silent Interception:** Matched messages bypass the primary inbox, go straight to the archive/silent tab, and suppress push notifications without disturbing you.
* **Quick Silence Action:** Long-press or select text in any message to instantly create a silent filter rule for that phrase or sender right from the conversation view.
* **Persistent Backup & Auto-Restore:** Rules are safely persisted across app updates and can be exported/imported as clean JSON configurations.

### 💬 3. Modern Conversation UI & Interactive Bubbles
* **Rounded Input Pill & Instant SIM Chip:** A sleek messaging input that lets you toggle between SIM 1 and SIM 2 instantly with zero layout shifts or keyboard dismissal.
* **Minimalist Message Status Indicators:** Real-time transmission status directly in the bubble metadata: Clock for pending, Single Tick (✓) for sent, Double Tick (✓✓) in Linear Indigo for confirmed delivery, and Warning Exclamation with an inline **Retry** button for failed dispatches.
* **Uniform Obsidian Borders:** Clean, distraction-free message cards free of erratic dotted or colored borders.
* **Interactive Smart Hyperlinks:** Instant tap actions for web URLs (open in browser or copy), phone numbers, 4+ digit codes (with hyphens/spaces), and email addresses.
* **Compact Context Action Menu:** Long-press or text selection summons a vertical card offering **Copy message**, **Copy selected text**, **Select message**, and **Silence phrase**, dismissed immediately by tapping anywhere outside.
* **Smart Contact Avatars:** Shows contact photos when available, cleanly falling back to capitalized initials or a discrete `#` symbol for unsaved alphanumeric or numeric numbers.

### ⚡ 4. Shimmer Splash Screen & High-Performance Architecture
* **Instant Cold Starts:** Full-screen ambient shimmer splash screen bridges cold app startup directly into indexed Room SQLite storage, eliminating empty message flashes.
* **Smooth 120Hz Animations:** Powered entirely by Jetpack Compose Material 3 and reactive Kotlin StateFlows.
* **Adaptive Dark & Light Themes:** Crisp contrast in obsidian dark mode and clean readability in light mode.

### 🔒 5. 100% Local-First & Private
* **Zero Internet Permission:** Tidy SMS does not request `android.permission.INTERNET`. It is physically impossible for the app to transmit your messages over the network.
* **Direct Telephony Integration:** Seamlessly syncs with Android's system telephony database and maintains an optimized local Room database for instantaneous search and indexing.

---

## 🏗️ Architecture & Tech Stack

```
com.linearsms
├── data
│   ├── database/       # Room Database, DAOs & Entities (Messages, FilterRules, CategoryMappings)
│   ├── filter/         # FilterRuleEngine, Keyword Matchers, Backup & Restore Manager
│   ├── repository/     # SmsRepository, ContactRepository, CategoryRepository
│   ├── telephony/      # TelephonyProvider, TelephonySyncManager, MmsContentResolver
│   └── receiver/       # SmsReceiver, WAP push, HeadlessSmsSendService
├── ui
│   ├── components/     # TidySplashScreen, WhatsApp-style ChatBar, SimSelectorSheet, ContactAvatar
│   ├── screens/        # HomeScreen, ConversationDetailScreen, SettingsScreen, FilterRulesScreen
│   ├── theme/          # Color, Type, Shape, Theme (Linear-inspired obsidian palette)
│   └── viewmodel/      # HomeViewModel, ConversationViewModel, SettingsViewModel
└── util/               # PhoneNumberFormatter, RelativeTimeFormatter, OtpExtractor
```

* **UI Layer:** Jetpack Compose (BOM 2024.11.00), Material 3, Navigation Compose.
* **Architecture:** Unidirectional Data Flow (UDF), MVVM pattern with `StateFlow` and `SharedFlow`.
* **Database:** Android Room 2.6.1 with KSP (Kotlin Symbol Processing).
* **System Roles:** Official Android Default SMS Handler (`RoleManager.ROLE_SMS`), `SMS_DELIVER_ACTION`, `WAP_PUSH_DELIVER_ACTION`.
* **Build System:** Gradle Kotlin DSL (`build.gradle.kts`), Target SDK 35, Min SDK 26 (Android 8.0+).

---

## 🚀 Getting Started

### Prerequisites
* **Android Studio:** Ladybug (2024.2.1) or newer
* **JDK:** OpenJDK 17 or JetBrains Runtime 17+
* **Android SDK:** Platform 35 (`compileSdk = 35`, `minSdk = 26`)

### Build & Run from Source

1. **Clone the repository:**
   ```bash
   git clone https://github.com/manikantjha/linearsms.git
   cd linearsms
   ```

2. **Build Debug APK:**
   ```bash
   ./gradlew assembleDebug
   ```

3. **Set up persistent release signing (one-time) & build signed Release APK (`tidysms-1.0.0.apk`):**
   - Windows (PowerShell):
     ```powershell
     .\scripts\generate-release-keystore.ps1
     .\scripts\build-release.ps1
     ```
   - Linux / macOS:
     ```bash
     ./scripts/generate-release-keystore.sh
     ./scripts/build-release.sh
     ```
   The signed release APK and its `SHA256SUMS.txt` will be generated at:
   ```
   app/build/outputs/apk/release/tidysms-1.0.0.apk
   app/build/outputs/apk/release/SHA256SUMS.txt
   ```
   *(Do not commit `release.keystore` or `keystore.properties`—both are gitignored.)*

4. **Install to Connected Device:**
   ```bash
   adb install -r app/build/outputs/apk/release/tidysms-1.0.0.apk
   ```

5. **Set as Default SMS App:**
   On initial launch, tap **Set as Default** when prompted by Android. Granting the Default SMS role automatically enables SMS permissions (`READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`) without separate permission prompts.

### 🤖 GitHub Actions Release (Manual Trigger)

Before running the workflow for the first time, add the 4 signing secrets printed by `scripts/generate-release-keystore.ps1` (or `.sh`) to **GitHub Repository → Settings → Secrets and variables → Actions**:
* `RELEASE_KEYSTORE_BASE64`
* `RELEASE_KEYSTORE_PASSWORD`
* `RELEASE_KEY_ALIAS`
* `RELEASE_KEY_PASSWORD`

Then build and publish a signed release APK directly from the GitHub web interface:
1. Navigate to the **Actions** tab on your GitHub repository.
2. In the left sidebar, click **Build & Publish Release APK**.
3. Click the **Run workflow** dropdown on the right.
4. Enter the **Release Tag** (e.g., `v1.0.0`), **Release Title**, and optional changelog notes.
5. Click **Run workflow**. The CI will compile the project, sign `tidysms-1.0.0.apk` with your persistent release key, verify the APK with `apksigner`, generate `SHA256SUMS.txt`, and publish both to your repository's **Releases** section along with the signing certificate's SHA-256 fingerprint.

### 📱 Sideloading & Android Security Notes

* **Consistent Release Key:** Both local builds and GitHub Releases use your persistent release keystore (never the debug key), so updates install cleanly over older releases and users can verify the signing certificate SHA-256 fingerprint.
* **Android 13–15+ "Restricted Settings":** Because Android restricts sensitive SMS roles for APKs installed directly from a browser or file manager, Android may show a one-time *"Restricted setting"* prompt. If shown, Tidy SMS guides you directly to **App info → ⋮ (top right) → Allow restricted settings** (or you can install via `adb install` / [Obtainium](https://github.com/ImranR98/Obtainium)).
* **Google Play Protect:** Play Protect may prompt to scan or warn about an unrecognized developer certificate for any non-Play-Store SMS app on first install. You can optionally submit signed GitHub Release APKs for review via [Google's Play Protect Appeal Form](https://support.google.com/googleplay/android-developer/contact/protectappeals) at no cost.

---

## 📋 Android Permissions

Tidy SMS requires standard Android telephony permissions to function as your default SMS client:

| Permission | Purpose |
| :--- | :--- |
| `android.permission.READ_SMS` | Read and synchronize existing message history from device storage. |
| `android.permission.RECEIVE_SMS` | Intercept incoming messages in real-time to evaluate silent filter rules. |
| `android.permission.SEND_SMS` | Transmit outgoing SMS messages via selected SIM card. |
| `android.permission.READ_CONTACTS` | Display saved contact names and photos on message threads. |
| `android.permission.POST_NOTIFICATIONS` | Deliver local alerts for non-filtered primary inbox messages (Android 13+). |

*Note: Tidy SMS intentionally excludes `android.permission.INTERNET` to guarantee complete privacy.*

---

## 📄 License

This project is licensed under the [Apache License 2.0](LICENSE).
