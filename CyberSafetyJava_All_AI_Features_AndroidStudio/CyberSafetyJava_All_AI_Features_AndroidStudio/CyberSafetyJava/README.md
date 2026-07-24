# CyberShield — Native Java Android Application

CyberShield is a native **Java** Android Studio project implementing the user-facing cyber + physical safety application described in `docs/SOURCE_APPLICATION_SPECIFICATION.md`.

## Modules

- `app` — Android phone/tablet application (`minSdk 26`, `targetSdk 35`).
- `wear` — Wear OS companion starter (`minSdk 30`, `targetSdk 35`).

## Open and run in Android Studio

1. Extract the ZIP.
2. Open the extracted `CyberSafetyJava` folder in Android Studio.
3. Select **JDK 17** for Gradle.
4. Install Android SDK Platform 35 if Android Studio asks for it.
5. Allow Gradle sync to download the pinned Gradle/AGP dependencies.
6. Choose the `app` run configuration and run on an Android 8.0+ emulator or device.
7. Choose the `wear` configuration for a Wear OS 3+ emulator/device.

The included Gradle wrapper is pinned to Gradle `8.11.1`; Android Gradle Plugin is pinned to `8.9.1`.

## First-run demo

The app starts with onboarding:

1. Choose English, Hindi or Gujarati.
2. Accept the safety limitations notice.
3. Enter a demo name, phone and 4–6 digit PIN.
4. Grant location/notification access when desired.
5. Add a trusted contact or skip with a warning.

No real OTP, police dispatch or government filing occurs in the runnable demo.

## Implemented application workflows

### Emergency protection

- One-tap SOS and long-press silent SOS.
- Cancellation countdown.
- Foreground location service using Android `LocationManager`.
- Active incident persistence across navigation.
- Offline encrypted operation queue.
- User-confirmed SMS fallback intent.
- Call-112 action.
- Trusted-contact management and demo delivery state.
- Dead-man check-in and escalation queue.
- Incident-bound emergency chat UI.
- Responder timeline and demo status advancement.
- Home-screen widget, launcher shortcuts and quick-settings tile.
- Opt-in shake trigger service.
- Voice-trigger architecture/test screen.
- Boot recovery for active tracking and enabled shake service.

### Cybercrime reporting

- Category-based structured form.
- Immediate-danger branch to SOS.
- Encrypted local draft autosave.
- Platform/account/financial-loss fields.
- Explainable phishing, fake-profile and harassment indicators.
- Deepfake screenshot and recorded-video upload screen connected to a configurable Kaggle GPU API.
- Original evidence selection and metadata retention.
- Evidence IDs, SHA-256 metadata receipt and chained hash receipt.
- Complaint draft preview with officer-review disclaimer.
- Submission receipt, incident list, search and status timeline.
- Add-more-evidence flow.

### Preventive safety and account controls

- Public privacy exposure score.
- Advisory unsafe-zone visualization.
- Offline awareness cards.
- Notification privacy controls.
- Profile, consent history and account-deletion request flow.
- English, Hindi and Gujarati resources for critical emergency UI.
- Android Keystore-backed AES-GCM encryption helper.

## Architecture

The project separates:

- `core` — UI toolkit, localization, connectivity, encryption, hashing and shared utilities.
- `data` — incidents, evidence, contacts and offline queue repositories.
- `features` — SOS, cyber reporting, evidence, scans, incidents, safety and settings.
- `system` — background sync, boot recovery, tile and widget integrations.
- `wear` — independent Wear OS companion module.

See `docs/PROJECT_ARCHITECTURE.md`, `docs/API_INTEGRATION.md` and `docs/FEATURE_MATRIX.md`.

## Deepfake model integration

The deepfake feature now uses a real remote inference boundary:

- Screenshot/image -> Effort CLIP-L/14 FaceForensics++ checkpoint.
- Recorded video -> GenConViT ED/VAE checkpoint(s).
- API URL -> Firebase Remote Config with a built-in ngrok fallback.
- Models and secret tokens remain on Kaggle; they are not bundled in the APK.

Follow `docs/DEEPFAKE_INTEGRATION_SETUP.md`. The ready Kaggle notebook is `kaggle_backend/Kaggle_Deepfake_Model_API.ipynb`.

## Production integration boundary

This project intentionally does **not** pretend to provide unauthorized live integrations. Replace the local/demo adapters before production use:

- OTP/OAuth/JWT authentication.
- ERSS/112 or police dispatch adapter.
- Cybercrime filing/status APIs.
- Guardian push/SMS provider.
- WebSocket responder tracking and chat.
- Resumable evidence object storage.
- Server-authoritative evidence hash chain and trusted timestamps.
- Phishing/profile/harassment/deepfake/exposure AI services.
- FCM credentials.
- Aggregated privacy-preserving risk-map data.
- Wear OS Data Layer phone bridge.

## Security note

The offline queue and cyber-report draft use Android Keystore-backed AES-GCM. The local repository itself remains a demonstration store; move all sensitive production records to an encrypted database/app-private storage and enforce backend authorization, retention and audit policy.

## Validation

See `BUILD_VALIDATION.md`. Java sources were compiled against an Android API 35 platform JAR and all XML resources were parsed. A complete Gradle APK build could not be executed in the generation environment because external Gradle/Google Maven downloads and an installed Android SDK were unavailable there.
