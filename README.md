# WhatsApp Shield

WhatsApp Shield is an Android app and FastAPI service that helps identify scam-like messages and suspicious links. It combines a scikit-learn classifier, threat-category rules, optional Google Safe Browsing checks, and an Android notification monitor.

> This project is an aid, not a guarantee. A “no scam detected” result does not prove that a message is safe.

## Features

- Analyze message text with a trained machine-learning model.
- Identify OTP, payment, impersonation, phishing, prize, job, and suspicious-link patterns.
- Extract and optionally check up to five URLs per message.
- Monitor notifications through Android’s notification-listener service.
- Store detection history locally in the Android app.
- Rate-limit backend prediction requests.

## Project layout

```text
backend/       FastAPI API and URL intelligence
ai-engine/     Training, evaluation, datasets, and runtime model
android-app/   Kotlin Android application
```

The backend loads `ai-engine/models/scam_detector.joblib` and `ai-engine/models/scam_threshold.txt` at startup. Keep these files together.

## Run the backend locally

Requirements: Python 3.10+ is recommended. From the project root:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r backend\requirements.txt
python -m uvicorn backend.main:app --reload --host 0.0.0.0 --port 8000
```

Start Uvicorn from the project root because model paths are resolved relative to it.

### API endpoints

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/` | Basic service message |
| `GET` | `/health` | Health information |
| `POST` | `/predict` | Classify a message |

Example request:

```powershell
Invoke-RestMethod -Uri http://127.0.0.1:8000/predict -Method Post -ContentType "application/json" -Body (ConvertTo-Json @{ text = "Your account needs verification. Do not share your OTP." })
```

Messages are limited to 10,000 characters. The backend allows 30 prediction requests per client IP per 60 seconds.

### Optional Google Safe Browsing

Without a key, URL checks return `UNAVAILABLE`. To enable them locally:

```powershell
$env:GOOGLE_SAFE_BROWSING_API_KEY = "<YOUR_GOOGLE_SAFE_BROWSING_KEY>"
python -m uvicorn backend.main:app --host 0.0.0.0 --port 8000
```

Never commit this key or put it in Android source code.

## Build the Android app

Open `android-app` in Android Studio with a compatible Android SDK and JDK. The project uses minimum SDK 26, target SDK 37, Java 11 compatibility, Kotlin, Jetpack Compose, and Retrofit.

```powershell
cd android-app
.\gradlew.bat assembleDebug
```

The app is intentionally configured for the local emulator backend:

```text
http://10.0.2.2:8000/
```

`10.0.2.2` maps an Android emulator to the host computer. For a physical device, update `app/src/main/java/com/whatsappshield/network/RetrofitClient.kt` to a reachable LAN address. Do not add a public deployment URL until backend access is intentionally enabled.

The manifest requests Internet access and notification permission and registers a notification-listener service. Cleartext traffic currently supports local HTTP development; remove or restrict `usesCleartextTraffic="true"` before production.

## Model workflow

Training and evaluation scripts are in `ai-engine`. Install training dependencies when needed:

```powershell
python -m pip install -r ai-engine\requirements.txt
cd ai-engine
python train_models.py
```

Retraining can replace the runtime model and threshold, so validate both before starting the backend.

## Data and privacy

- Training datasets and generated review files are ignored by Git.
- Virtual environments, IDE files, Gradle caches, build output, local properties, certificates, and secrets are ignored.
- When configured, Safe Browsing sends extracted URLs to Google.
- Review notification-monitor behavior and data retention before distributing the app.

## Publishing checklist

1. Confirm no API key, `.env`, `local.properties`, signing key, or virtual environment is staged.
2. Keep the Android client pointed at a local or explicitly approved backend.
3. Do not publish a deployed backend URL until access controls and rate limits are ready.
4. Remove or restrict cleartext traffic for production.
5. Build the Android app and test `/health` and `/predict` locally.
6. Decide whether the binary model should remain in Git or use deployment storage.

## License

No license has been selected yet. Add one before treating this as an open-source repository.
