# AI Feature Integration Changes

Only these application areas were changed:

- Suspicious-link scanner: OpenRouter-backed URL pattern analysis.
- Fake-profile indicator scanner: 1–4 profile screenshots through OpenRouter vision.
- Threat/harassment scanner: 1–6 ordered chat screenshots through OpenRouter vision.
- Shared safety-AI HTTP client and Firebase Remote Config endpoint resolver.
- English, Hindi and Gujarati strings for the new UI.
- Remote Config defaults for the three new endpoints.

The existing deepfake scanner, SOS, reporting, evidence, incidents, settings, map, awareness and wearable code remain in place.

## Credentials

Do not put OpenRouter keys in this project. Store them only as Kaggle Secrets. Add your own Firebase `google-services.json` at `app/google-services.json`.

## Build validation note

XML resources and Python backend/notebook syntax were validated in the artifact environment. A full Android Gradle build could not be run there because the Gradle distribution could not be downloaded, so run Gradle Sync and `assembleDebug` in Android Studio after adding `google-services.json`.
