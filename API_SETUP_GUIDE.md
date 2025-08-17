# Cultural Guide App - API Setup Guide

Follow these steps to set up all required API services for your app.

## 1. OpenAI API Setup (for GPT-5)

### Step 1: Create OpenAI Account
1. Go to https://platform.openai.com/signup
2. Sign up with email or Google/Microsoft account
3. Verify your email

### Step 2: Add Payment Method
1. Go to https://platform.openai.com/account/billing/payment-methods
2. Add a credit card (required even for testing)
3. Set usage limits at https://platform.openai.com/account/limits

### Step 3: Generate API Key
1. Go to https://platform.openai.com/api-keys
2. Click "Create new secret key"
3. Name it (e.g., "CulturalGuideApp")
4. **IMPORTANT**: Copy the key immediately (you won't see it again!)
5. Save it securely

### Step 4: Check GPT-5 Access
1. Go to https://platform.openai.com/account/rate-limits
2. Verify you have access to GPT-5 models
3. If not available, you may need to request access or use GPT-4

---

## 2. Google Maps Platform Setup

### Step 1: Create Google Cloud Account
1. Go to https://console.cloud.google.com
2. Sign in with Google account
3. Accept terms and conditions

### Step 2: Create New Project
1. Click "Select a project" → "New Project"
2. Name: "CulturalGuideApp"
3. Click "Create"
4. Wait for project creation

### Step 3: Enable Billing
1. Go to https://console.cloud.google.com/billing
2. Click "Link a billing account"
3. Add payment method
4. You get $200 free credit for first 90 days!

### Step 4: Enable Required APIs
Go to https://console.cloud.google.com/apis/library and enable:

1. **Maps SDK for Android**
   - Search "Maps SDK for Android"
   - Click on it → Click "Enable"

2. **Places API**
   - Search "Places API"
   - Click on it → Click "Enable"

3. **Geocoding API**
   - Search "Geocoding API"
   - Click on it → Click "Enable"

### Step 5: Create API Key
1. Go to https://console.cloud.google.com/apis/credentials
2. Click "Create Credentials" → "API Key"
3. Copy the API key
4. Click "Restrict Key"

### Step 6: Restrict API Key (Important for security!)
1. Under "Application restrictions":
   - Select "Android apps"
   - Click "Add an item"
   - Add your app's package name: `com.culturalguide.app`
   - Add SHA-1 fingerprint (see below)

2. Under "API restrictions":
   - Select "Restrict key"
   - Select these APIs:
     - Maps SDK for Android
     - Places API
     - Geocoding API

### Getting SHA-1 Fingerprint:
```bash
# For debug key (development):
cd C:\Users\carlo
keytool -list -v -keystore .android\debug.keystore -alias androiddebugkey -storepass android -keypass android

# Copy the SHA-1 fingerprint that appears
```

---

## 3. ElevenLabs Setup (Voice)

### Step 1: Create Account
1. Go to https://elevenlabs.io/sign-up
2. Sign up with email or Google account
3. Verify email

### Step 2: Choose Plan
1. Start with Free plan (10,000 characters/month)
2. Upgrade later if needed at https://elevenlabs.io/subscription

### Step 3: Get API Key
1. Go to https://elevenlabs.io/profile
2. Click on "Profile + API Key"
3. Copy your API key
4. Save it securely

### Step 4: Test Voices (Optional)
1. Go to https://elevenlabs.io/voice-lab
2. Test different voices to choose your favorites
3. Note the Voice IDs you want to use

---

## 4. Add API Keys to Your App

### Option A: Direct in Code (For Testing Only)

**WARNING**: Never commit API keys to GitHub!

1. **OpenAI Key** - Edit these files:
   - `app/src/main/java/com/culturalguide/app/LLMService.kt`
   - `app/src/main/java/com/culturalguide/app/EnhancedLLMService.kt`
   
   Replace:
   ```kotlin
   private const val apiKey = "your-openai-api-key-here"
   ```
   With:
   ```kotlin
   private const val apiKey = "sk-..." // Your actual key
   ```

2. **Google Maps Key** - Edit:
   - `app/src/main/AndroidManifest.xml`
   
   Replace:
   ```xml
   android:value="YOUR_GOOGLE_MAPS_API_KEY_HERE"
   ```
   With:
   ```xml
   android:value="AIza..." // Your actual key
   ```
   
   - `app/src/main/java/com/culturalguide/app/LocationContextService.kt`
   
   Replace:
   ```kotlin
   private const val GOOGLE_MAPS_API_KEY = "your-google-maps-api-key"
   ```
   With:
   ```kotlin
   private const val GOOGLE_MAPS_API_KEY = "AIza..." // Your actual key
   ```

3. **ElevenLabs Key** - Edit:
   - `app/src/main/java/com/culturalguide/app/VoiceNarrationService.kt`
   
   Replace:
   ```kotlin
   private const val API_KEY = "your-elevenlabs-api-key-here"
   ```
   With:
   ```kotlin
   private const val API_KEY = "..." // Your actual key
   ```

### Option B: Using local.properties (Recommended)

1. Edit `local.properties` file (this file is gitignored by default)
2. Add your keys:
   ```properties
   OPENAI_API_KEY=sk-...your-key-here
   GOOGLE_MAPS_API_KEY=AIza...your-key-here
   ELEVENLABS_API_KEY=...your-key-here
   ```

3. Access in build.gradle and code (see ApiKeyManager.kt below)

---

## 5. Test Your Setup

After adding all API keys, test each service:

### Test OpenAI:
1. Run the app
2. Type any message
3. Check if you get a response

### Test Google Maps:
1. Grant location permission
2. Check if address appears instead of just coordinates
3. Look for nearby places in responses

### Test ElevenLabs:
1. Tap the speaker icon (when implemented)
2. Listen for voice narration

---

## 6. Monitor Usage & Costs

### OpenAI:
- Usage: https://platform.openai.com/usage
- Billing: https://platform.openai.com/account/billing

### Google Cloud:
- Dashboard: https://console.cloud.google.com/home/dashboard
- Billing: https://console.cloud.google.com/billing

### ElevenLabs:
- Usage: https://elevenlabs.io/subscription
- Check character count regularly

---

## 7. Troubleshooting

### OpenAI Issues:
- "Invalid API key": Check key is copied correctly
- "Insufficient quota": Add payment method
- "Model not found": Use gpt-4-turbo-preview if GPT-5 not available

### Google Maps Issues:
- "API key not valid": Check restrictions match your app
- "This API project is not authorized": Enable required APIs
- No address showing: Check Geocoding API is enabled

### ElevenLabs Issues:
- "Unauthorized": Check API key
- "Quota exceeded": Upgrade plan or wait for reset
- No audio: Check Android audio permissions

---

## 8. Security Best Practices

1. **Never commit API keys to version control**
2. **Use environment variables or secure storage**
3. **Implement API key rotation regularly**
4. **Set usage limits and alerts**
5. **Use restricted API keys for production**
6. **Monitor for unusual usage patterns**

---

## Need Help?

- OpenAI Support: https://help.openai.com
- Google Maps Support: https://developers.google.com/maps/support
- ElevenLabs Support: https://help.elevenlabs.io

---

## Next Steps

Once all APIs are configured:
1. Build and run the app
2. Test all features
3. Monitor initial usage
4. Adjust rate limits if needed
5. Consider implementing caching to reduce API calls