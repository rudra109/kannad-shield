# CyberShield — Complete Setup for All Five AI Features

This guide applies to these deliverables:

- `CyberSafetyJava_All_AI_Features_AndroidStudio.zip`
- `CyberShield_Unified_AI_API_Kaggle.ipynb`

The final architecture is:

```text
Android Java application
        ↓
Firebase Remote Config (public API URL + endpoint paths only)
        ↓
Fixed ngrok HTTPS domain
        ↓
One Kaggle FastAPI notebook
        ├── Effort .pth → screenshot deepfake analysis
        ├── GenConViT ED + VAE .pth → recorded-video analysis
        ├── OpenRouter key 1 → suspicious-link analysis
        ├── OpenRouter key 2 → fake-profile screenshot analysis
        └── OpenRouter key 3 → chat-screenshot threat/harassment analysis
```

## Important correction about three OpenRouter keys

Three keys are useful for:

- keeping usage separated by feature;
- assigning different spending caps;
- revoking one feature without stopping the others;
- identifying which feature consumed credits.

They do **not** create unlimited usage. Keys created under the same OpenRouter account/workspace still use the same account credits and may share provider/account rate limits. Do not create keys to bypass a provider limit. For a reliable jury demonstration, use regular paid model routes with a small amount of OpenRouter credit instead of depending on `:free` routes.

The keys are not tied to a model. The Kaggle notebook selects the model for each key.

---

# Part A — Create the three OpenRouter API keys

## A1. Open the OpenRouter Keys page

Sign in to OpenRouter and open the API Keys section.

Create **normal API keys**, not a Management API Key.

## A2. Create the link-analysis key

Recommended name/label:

```text
CyberShield-Link-Scanner
```

Optional spending limit for a hackathon test:

```text
$2–$5
```

Copy the key once. It normally begins with:

```text
sk-or-v1-
```

This key will later be saved in Kaggle as:

```text
OPENROUTER_LINK_API_KEY
```

The notebook uses this model by default:

```text
google/gemini-2.5-flash-lite
```

The link feature performs AI-only lexical/context analysis. It does not open the website and does not query Safe Browsing, VirusTotal, PhishTank, DNS, WHOIS, or another reputation service.

## A3. Create the profile-analysis key

Recommended label:

```text
CyberShield-Fake-Profile
```

Save it in Kaggle as:

```text
OPENROUTER_PROFILE_API_KEY
```

Default model:

```text
google/gemini-2.5-flash
```

This model receives 1–4 user-selected profile screenshots and returns only visible risk indicators. It does not prove that an account is fake.

## A4. Create the harassment-analysis key

Recommended label:

```text
CyberShield-Harassment-Analyzer
```

Save it in Kaggle as:

```text
OPENROUTER_HARASSMENT_API_KEY
```

Default model:

```text
google/gemini-2.5-flash
```

This model receives 1–6 chat screenshots in conversation order and returns threat/harassment indicators, escalation risk, immediate-danger status, and recommended safety actions.

## A5. Never put these keys in Android or Firebase

Do not place OpenRouter keys in:

```text
strings.xml
BuildConfig
google-services.json
Firebase Remote Config
Java source
assets/
GitHub
```

An APK can be decompiled. All three keys belong only in **Kaggle Secrets**.

---

# Part B — Configure Kaggle Secrets

Open the Kaggle notebook and locate **Add-ons → Secrets** or the Secrets section in the right panel.

Create and attach all five secrets to the notebook:

| Kaggle secret label | Value |
|---|---|
| `NGROK_AUTHTOKEN` | Your ngrok authtoken |
| `NGROK_DOMAIN` | `abstract-excuse-retrain.ngrok-free.dev` or your assigned hostname, without `https://` |
| `OPENROUTER_LINK_API_KEY` | The Link Scanner OpenRouter key |
| `OPENROUTER_PROFILE_API_KEY` | The Fake Profile OpenRouter key |
| `OPENROUTER_HARASSMENT_API_KEY` | The Harassment Analyzer OpenRouter key |

Secret labels are case-sensitive.

Correct domain value:

```text
abstract-excuse-retrain.ngrok-free.dev
```

Incorrect:

```text
https://abstract-excuse-retrain.ngrok-free.dev/
```

---

# Part C — Import and run the unified Kaggle notebook

## C1. Import the notebook

Upload/open:

```text
CyberShield_Unified_AI_API_Kaggle.ipynb
```

This replaces the old deepfake-only notebook.

## C2. Notebook settings

Set:

```text
Accelerator: GPU T4 or GPU P100
Internet: On
```

Attach the Kaggle input containing:

```text
effort_clip_L14_trainOn_FaceForensic.pth
genconvit_ed_inference.pth
genconvit_vae_inference.pth
```

## C3. Run every cell in order

Run cells from top to bottom.

The notebook will:

1. Verify CUDA and the GPU.
2. Find the three `.pth` files.
3. Install FastAPI, ngrok, model dependencies, Requests, and Pillow.
4. Clone the official Effort and GenConViT repositories.
5. Download the CLIP ViT-L/14 base required by Effort.
6. Write the unified FastAPI backend.
7. Read five Kaggle Secrets.
8. Start FastAPI on port 8000.
9. Start the fixed ngrok endpoint.
10. Test the public `/health` endpoint.

## C4. Expected `/health` result

The output should show:

```json
{
  "status": "online",
  "cuda_available": true,
  "gpu_name": "Tesla T4",
  "openrouter": {
    "link_key_configured": true,
    "profile_key_configured": true,
    "harassment_key_configured": true,
    "link_model": "google/gemini-2.5-flash-lite",
    "profile_model": "google/gemini-2.5-flash",
    "harassment_model": "google/gemini-2.5-flash"
  }
}
```

The full response also shows checkpoint paths and repository status.

## C5. Endpoints generated by the notebook

```text
GET  /
GET  /health
GET  /docs
POST /scan-image
POST /scan-video
POST /scan-link
POST /analyze-profile
POST /analyze-harassment
```

With your current ngrok domain:

```text
https://abstract-excuse-retrain.ngrok-free.dev/docs
```

The link stays the same when you reuse the same ngrok account domain, but the API is online only while Kaggle, FastAPI, and ngrok are running.

---

# Part D — Test every endpoint in Swagger before Android

Open:

```text
https://abstract-excuse-retrain.ngrok-free.dev/docs
```

## D1. Test suspicious link

Open:

```text
POST /scan-link
```

Enter:

```text
url: https://example-login-security-check.com/verify
context: Received in a message asking me to verify my account urgently
```

Expected fields:

```text
risk_score
risk_level
confidence
category
summary
indicators
recommended_actions
limitation
model
processing_ms
```

The limitation must say that no live reputation database was checked.

## D2. Test fake-profile indicators

Open:

```text
POST /analyze-profile
```

Upload 1–4 screenshots through the repeated `files` field.

Optional fields:

```text
platform
username
notes
```

Expected fields:

```text
indicator_score
risk_level
confidence
conclusion
indicators
missing_information
recommended_actions
disclaimer
```

## D3. Test harassment analysis

Open:

```text
POST /analyze-harassment
```

Upload 1–6 screenshots in chronological order.

Optional field:

```text
context
```

Expected fields:

```text
overall_risk_score
severity
confidence
immediate_danger
summary
escalation_pattern
categories
evidence_signals
recommended_actions
disclaimer
```

## D4. Re-test deepfake endpoints

Also test:

```text
POST /scan-image
POST /scan-video
```

This confirms that adding OpenRouter did not break the existing `.pth` model integration.

---

# Part E — Firebase Remote Config

The application reuses the existing public base URL parameter:

```text
deepfake_api_base_url
```

Keep its value:

```text
https://abstract-excuse-retrain.ngrok-free.dev
```

Do not add a trailing slash.

Keep the four existing deepfake parameters:

| Key | Type | Value |
|---|---|---|
| `deepfake_api_base_url` | String | `https://abstract-excuse-retrain.ngrok-free.dev` |
| `deepfake_image_endpoint` | String | `/scan-image` |
| `deepfake_video_endpoint` | String | `/scan-video` |
| `deepfake_feature_enabled` | Boolean | `true` |

Add these four new parameters separately:

| Key | Type | Value |
|---|---|---|
| `safety_ai_link_endpoint` | String | `/scan-link` |
| `safety_ai_profile_endpoint` | String | `/analyze-profile` |
| `safety_ai_harassment_endpoint` | String | `/analyze-harassment` |
| `safety_ai_features_enabled` | Boolean | `true` |

Do not use **Conditional value**, **Rollout**, or **Personalisation**. Save each parameter and then click **Publish changes**.

When your ngrok domain changes, update only:

```text
deepfake_api_base_url
```

All five features use that same base URL.

---

# Part F — Prepare the Android project

## F1. Extract the project

Extract:

```text
CyberSafetyJava_All_AI_Features_AndroidStudio.zip
```

Open this folder in Android Studio:

```text
CyberSafetyJava
```

## F2. Add Firebase credentials

Download `google-services.json` from your Firebase Android app with package name:

```text
com.cybersafety.guardian
```

Place it exactly at:

```text
CyberSafetyJava/app/google-services.json
```

Do not place it at project root or under `src/main`.

## F3. Android Studio configuration

Use:

```text
JDK: 17
Compile SDK: 35
```

Then:

1. Open the project.
2. Allow Gradle sync.
3. Install missing SDK components if Android Studio asks.
4. Select the `app` run configuration.
5. Build and run on a real phone or emulator.

The project already contains the Firebase Remote Config dependency and Google Services plugin support.

---

# Part G — What was changed in the Android application

Only the three unfinished scanner screens and their shared API/configuration support were changed.

## G1. Suspicious-link scanner

New behavior:

```text
Paste URL
+ optional message context
→ POST /scan-link
→ OpenRouter link key
→ score, confidence, indicators, actions, limitation
```

The server never opens the submitted website.

## G2. Fake-profile indicators

New behavior:

```text
Select 1–4 screenshots
+ optional platform, username and notes
→ POST /analyze-profile
→ OpenRouter profile key + vision model
→ visible indicators and uncertainty
```

## G3. Threat/harassment analysis

New behavior:

```text
Select 1–6 chat screenshots in order
+ optional context
→ POST /analyze-harassment
→ OpenRouter harassment key + vision model
→ severity, escalation and safety actions
```

If immediate danger is selected or the AI result is critical, the screen provides the SOS action.

## G4. Unchanged features

The existing deepfake scanner, SOS, cyber-report workflow, evidence, incidents, settings, awareness, map, contacts, voice trigger, wearable module, and other unrelated code were left in place.

---

# Part H — Privacy settings

The Kaggle backend sends OpenRouter requests with:

```json
{
  "provider": {
    "data_collection": "deny",
    "require_parameters": true
  }
}
```

This restricts routing to providers that do not collect the submitted data under OpenRouter's endpoint policy metadata.

The notebook currently sets:

```text
OPENROUTER_ZDR=false
```

This gives better provider availability for the jury demo. To require strict Zero Data Retention, change Cell 7/Secrets configuration to:

```text
OPENROUTER_ZDR=true
```

Then restart FastAPI and test all three OpenRouter endpoints. If no compatible ZDR endpoint is available for the selected model, the request will fail instead of silently using another policy.

For the jury, use test screenshots rather than real victim conversations. Production deployment needs explicit consent, authentication, access controls, retention rules, encryption, audit logs, and a formal privacy/legal review.

---

# Part I — Troubleshooting

## `401` or `Invalid API key`

Check the three Kaggle Secret labels and values. Regenerate only the affected OpenRouter key when necessary.

## `402`, insufficient credits, or credit limit reached

Add OpenRouter credit or increase the spending limit assigned to that key. Three keys do not create separate account balances.

## `429 Too Many Requests`

Wait and retry. Separate keys do not guarantee bypass of account/provider rate limits.

## `/health` says a key is false

The relevant Kaggle Secret is missing, empty, misspelled, or not attached to the notebook.

## Android receives `HTTP 404`

You are running the old deepfake-only notebook. Start `CyberShield_Unified_AI_API_Kaggle.ipynb` and verify that `/docs` lists all five POST endpoints.

## Android receives `HTTP 502`

The Kaggle API is online, but OpenRouter rejected or could not complete the upstream request. Open the diagnostics cell and inspect:

```text
/kaggle/working/deepfake_uvicorn.log
```

## Android says server unavailable

Confirm:

```text
Kaggle session running
FastAPI cell running
ngrok cell running
/health returns HTTP 200
Firebase changes published
```

## Profile/harassment upload rejected

Limits:

```text
Profile screenshots: maximum 4
Harassment screenshots: maximum 6
Each screenshot: maximum 10 MB
```

## GenConViT CUDA out of memory

Change:

```text
GENCONVIT_MODE=genconvit
```

to:

```text
GENCONVIT_MODE=ed
```

Then restart FastAPI and ngrok.

---

# Part J — Jury-day checklist

Run this 20–30 minutes before presenting:

1. Open the unified Kaggle notebook.
2. Enable T4/P100 and Internet.
3. Confirm all five Secrets are attached.
4. Run every cell.
5. Confirm `/health` returns HTTP 200.
6. Confirm three OpenRouter key flags are `true`.
7. Test `/scan-link`.
8. Test `/analyze-profile` with one prepared profile screenshot.
9. Test `/analyze-harassment` with two prepared chat screenshots.
10. Test `/scan-image`.
11. Test `/scan-video`.
12. Launch the Android app.
13. Keep Kaggle open and the session active throughout the demo.

