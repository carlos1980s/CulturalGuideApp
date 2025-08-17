# 🎭 CulturalGuideApp - Winston Churchill AI Cultural Guide

An Android application that provides location-based cultural storytelling with Winston Churchill's personality, powered by Groq AI.

## ✨ Features

- 📍 **Location-Based Stories**: GPS-powered cultural narratives about your current location
- 🎭 **Winston Churchill AI**: Stories told in Churchill's distinctive voice and personality
- 🔊 **Natural Voice Narration**: Groq TTS with PlayAI voices for authentic audio experience
- 📱 **Modern Android UI**: Clean, intuitive interface with real-time updates
- ⏱️ **Customizable Frequency**: Adjust story generation timing (1-10 minutes)
- 🎯 **Contextual Content**: Rich cultural, historical, and architectural insights

## 🚀 Technologies

- **Android Kotlin** - Native Android development
- **Groq LLM API** - AI-powered story generation with `openai/gpt-oss-120b` model
- **Groq TTS API** - High-quality text-to-speech with PlayAI voices
- **GPS Location Services** - Real-time location tracking
- **Material Design** - Modern Android UI components
- **OkHttp + Gson** - API communication and JSON parsing

## 🔧 Setup Instructions

### 1. Clone the Repository
```bash
git clone https://github.com/carlos1980s/CulturalGuideApp.git
cd CulturalGuideApp
```

### 2. Configure API Keys

**Replace the placeholder API keys in these files:**

1. **`app/src/main/java/com/culturalguide/app/LLMService.kt`**
   ```kotlin
   private const val API_KEY = "YOUR_GROQ_API_KEY_HERE"
   ```

2. **`app/src/main/java/com/culturalguide/app/VoiceNarrationService.kt`**
   ```kotlin
   private const val API_KEY = "YOUR_GROQ_API_KEY_HERE"
   ```

### 3. Get Your Groq API Key

1. Visit [Groq Console](https://console.groq.com/)
2. Sign up for an account
3. Generate an API key
4. Replace `YOUR_GROQ_API_KEY_HERE` with your actual key

### 4. Build and Run

1. Open project in Android Studio
2. Sync Gradle files
3. Connect Android device or start emulator
4. Run the application

### Project Structure

```
CulturalGuideApp/
├── src/main/
│   ├── java/com/culturalguide/app/
│   │   ├── MainActivity.kt          # Main activity with location tracking
│   │   ├── ChatAdapter.kt           # RecyclerView adapter for chat messages
│   │   ├── ChatMessage.kt           # Data class for chat messages
│   │   ├── LLMService.kt            # Service for AI API integration
│   │   ├── LocationService.kt       # Location and POI management
│   │   └── CacheManager.kt          # Caching system for stories
│   └── res/
│       ├── layout/                  # XML layout files
│       ├── values/                  # Colors, strings, themes
│       └── drawable/                # Message background drawables
├── AndroidManifest.xml              # App permissions and configuration
└── build.gradle                     # Dependencies and build config
```

## How It Works

1. **Location Detection**: The app continuously tracks your GPS location
2. **Story Generation**: When you move to a new area (>100m), it automatically generates a story about that location
3. **Conversation**: You can also ask questions about your current location or any topic
4. **Caching**: Stories are cached locally to reduce API calls and enable offline access
5. **UI Updates**: All interactions happen through a clean chat interface

## API Integration

The app supports multiple LLM providers:

- **OpenAI GPT-3.5/4**: Default integration with conversational prompts
- **Claude (Anthropic)**: Alternative implementation ready for Claude API
- **Mock Mode**: For testing without API keys

## Permissions

The app requires these permissions:
- `ACCESS_FINE_LOCATION`: For precise GPS tracking
- `ACCESS_COARSE_LOCATION`: Fallback location method
- `INTERNET`: For API calls to generate stories
- `ACCESS_NETWORK_STATE`: To check connectivity

## Customization

### Adding New LLM Providers

1. Extend `LLMService.kt` with new API integration methods
2. Update request/response data classes as needed
3. Modify the API calling logic in `MainActivity.kt`

### Modifying Location Triggers

- Change `shouldTriggerLocationStory()` logic in `MainActivity.kt`
- Adjust the distance threshold (currently 100 meters)
- Modify location update intervals in the constants

### UI Customization

- Colors: Edit `res/values/colors.xml`
- Themes: Modify `res/values/themes.xml`
- Message styling: Update drawable resources
- Layout: Adjust XML files in `res/layout/`

## Testing

For testing without actual movement:
1. Use Android Studio's location simulation
2. Enable mock location mode
3. Use the `generateMockStory()` method for offline testing

## Future Enhancements

- Offline POI database integration
- Voice interaction capabilities  
- Photo recognition for landmarks
- Multi-language support
- Social features (share discoveries)
- Route planning with cultural stops

## Dependencies

Key libraries used:
- Google Play Services (Location, Maps)
- Retrofit (HTTP client)
- Material Components
- Gson (JSON parsing)
- Glide (Image loading - for future features)

## License

This project is open source. Feel free to modify and adapt for your needs.