# 🔑 ADD YOUR API KEYS

The app is ready to use, but you need to add your API keys first!

## Quick Setup (3 files to edit):

### 1️⃣ OpenAI API Key (for story generation)
**File:** `app/src/main/java/com/culturalguide/app/LLMService.kt`
**Line 23:** Replace `sk-proj-PASTE_YOUR_OPENAI_KEY_HERE`

Get your key at: https://platform.openai.com/api-keys

### 2️⃣ Google Maps API Key (for location services)
**File:** `app/src/main/AndroidManifest.xml`  
**Lines 49 & 54:** Replace `AIzaSy_PASTE_YOUR_GOOGLE_MAPS_KEY_HERE`

Get your key at: https://console.cloud.google.com/apis/credentials

### 3️⃣ ElevenLabs API Key (for voice narration)
**File:** `app/src/main/java/com/culturalguide/app/VoiceNarrationService.kt`
**Line 36:** Replace `PASTE_YOUR_ELEVENLABS_KEY_HERE`

Get your key at: https://elevenlabs.io/subscription

---

## Example API Keys Format:

- **OpenAI:** `sk-proj-abcdef123456...` (starts with sk-proj)
- **Google Maps:** `AIzaSyBxxx...` (starts with AIza)
- **ElevenLabs:** `abc123def456...` (random string)

---

## After Adding Keys:

1. Build the app: `./gradlew assembleDebug`
2. Install on your device
3. Grant location permissions
4. Press play button to start!

The app will tell you stories about your location every 3 minutes (adjustable with the slider from 1-10 minutes).