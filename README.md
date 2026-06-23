# WhatsApp Auto Sender

An Android app that automatically sends WhatsApp messages (text + image/video) to a
contact or group at a **scheduled date and time**. Bilingual (Arabic/English) UI,
light/dark themes, and a professional animated splash screen.

> Developed by **Bareq Maher** — https://github.com/bareqmaher-arch

---

## ✨ Features

- Schedule messages for a specific date & time (once / daily / weekly).
- Attach an image or a video together with the message text.
- Target a WhatsApp contact or a group.
- Fully automatic sending via an AccessibilityService that taps "Send" for you.
- Pick recipients from your WhatsApp contacts with search and multi-select.
- Choose which WhatsApp app sends the message (WhatsApp / Business / cloned app).
- Wakes the screen at send time so it works even when the phone is idle.
- Instant Arabic/English switching and light / dark / system themes.

## 🏗️ How to build

### Android Studio (recommended)
1. Open the project folder in **Android Studio** (Hedgehog or newer).
2. Wait for **Gradle Sync** to finish (dependencies download automatically).
3. Run on a device/emulator (Run ▶) or build an APK from
   `Build > Build Bundle(s)/APK(s) > Build APK(s)`.

### Command line
```bash
# Windows
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
gradlew.bat :app:assembleDebug

# Output: app/build/outputs/apk/debug/app-debug.apk
```

## 🔐 Required permissions

Open the in-app **Settings** screen and enable:
1. **Accessibility service** — taps the Send button automatically.
2. **Display over other apps** — opens WhatsApp at the scheduled time.
3. **Exact alarms** — fires precisely on time.
4. **Notifications** — shows sending progress.

It is also recommended to disable **battery optimization** for the app (and enable
Autostart on MIUI/HyperOS) so the system does not kill it before the scheduled time.

## ⚙️ How it works

1. On save, the app registers an exact alarm (`AlarmManager`) for the chosen time.
2. At that time a foreground service (`SenderService`) wakes the screen and opens
   WhatsApp with the content ready (direct chat via `wa.me` for text, or `ACTION_SEND`
   for media / groups).
3. The accessibility service detects the screen, selects the contact/group if needed,
   then taps through every step until the message is actually sent.

## ⚠️ Notes

- Auto-tapping relies on WhatsApp's UI; button ids can change between versions, so the
  app matches several signals (view-id, content-description, and "Send" keywords).
- For direct text-to-contact sending, add the phone number with its country code.
- A secure lock screen (PIN/pattern/fingerprint) cannot be bypassed by any app — that
  is an OS security boundary.
- Use this for personal scheduling only and respect WhatsApp's Terms of Service.

## 📁 Project structure

```
app/src/main/java/com/bareqmaher/whatsappautosender/
├── data/          # Room (entity, DAO, database, repository)
├── prefs/         # language & theme settings
├── scheduler/     # AlarmManager + receivers + sender/wake services
├── service/       # AccessibilityService (auto-tap)
├── ui/            # Compose UI (screens, theme, components)
└── util/          # locale, permissions, media, dates, WhatsApp apps/contacts
```

## 🧱 Tech stack

Kotlin · Jetpack Compose · Material 3 · Room · AlarmManager · AccessibilityService
