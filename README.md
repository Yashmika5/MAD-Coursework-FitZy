# 🏋️ FitZy - Your Personal Wellness Companion

<div align="center">
  
  ![FitZy Logo](app/src/main/res/drawable/ic_fitzy_big.png)
  
  [![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://www.android.com/)
  [![Kotlin](https://img.shields.io/badge/Language-Kotlin-blue.svg)](https://kotlinlang.org/)
  [![Firebase](https://img.shields.io/badge/Backend-Firebase-orange.svg)](https://firebase.google.com/)
  [![Material Design](https://img.shields.io/badge/Design-Material%20Design-blueviolet.svg)](https://material.io/)
  [![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

  **A comprehensive Android wellness application that tracks your fitness, monitors your mental health, and helps you achieve your wellness goals.**

</div>

---

## 📱 About FitZy

FitZy is a modern, feature-rich Android application designed to be your complete wellness companion. Built with Kotlin and following Material Design principles, FitZy combines fitness tracking, mental health monitoring, and goal management into one seamless experience. Whether you're tracking your daily steps, logging your sleep patterns, monitoring your water intake, or journaling your mood, FitZy has you covered.

### ✨ Why FitZy?

- 🎯 **All-in-One Solution**: Combines fitness tracking, mental wellness, and goal management
- 📊 **Data-Driven Insights**: Visual analytics and progress tracking
- 🔐 **Secure & Private**: Firebase Authentication with email verification
- 🎨 **Beautiful UI**: Modern Material Design with smooth animations
- 📱 **Intuitive Navigation**: Easy-to-use bottom navigation with fragment-based architecture
- ☁️ **Cloud Sync**: All your data safely stored and synchronized via Firebase

---

## 🚀 Features

### 🏃 Fitness Tracking

#### Step Counter
- **Real-time step tracking** using device sensors
- **Daily goal setting** and progress monitoring
- **Calories burned calculation** based on steps
- **Distance tracking** in kilometers
- **Active minutes** monitoring
- **Historical data** with visual charts
- **Pause/Resume** functionality for accurate tracking

#### Water Intake Tracker
- **Daily water consumption** monitoring
- **Custom intake goals** based on user preferences
- **Visual progress indicators** with beautiful animations
- **Quick add buttons** for common drink sizes
- **Hydration reminders** and notifications
- **Weekly and monthly statistics**

#### Sleep Tracker
- **Sleep duration logging** with start and end times
- **Sleep quality rating** system
- **Sleep patterns analysis** over time
- **Average sleep calculation**
- **Sleep goal tracking**
- **Visual sleep history** calendar view
- **Sleep quality insights** and recommendations

### 🧠 Mental Wellness Hub

#### Mood Journal
- **Daily mood tracking** with emoji-based rating system
- **Journal entries** with text notes
- **Mood history** with calendar view
- **Mood patterns analysis** over weeks and months
- **Private and secure** journal storage
- **Search and filter** past entries
- **Visual mood trends** and insights

#### Meditation Center
- **Guided meditation** sessions
- **Multiple meditation types** (mindfulness, breathing, relaxation)
- **Timer-based sessions** with customizable durations
- **Beautiful animations** using Lottie
- **Session completion tracking**
- **Meditation streak** monitoring
- **Calming audio** and visual feedback

### 🎯 Goal Management

- **Create custom wellness goals** (fitness, nutrition, mental health)
- **Track progress** with visual indicators
- **Set deadlines** and milestones
- **Goal categories** for organization
- **Completion badges** and rewards
- **Goal history** and achievements
- **Motivational reminders**

### 👤 User Profile & Settings

- **Complete user profile** with personal information
- **Profile picture upload** and management
- **Height and weight tracking** for accurate fitness calculations
- **Account settings** and preferences
- **Privacy controls**
- **Dark mode** support
- **Notification preferences**

### 🔔 Notifications System

- **Activity reminders** (drink water, take steps, meditate)
- **Goal achievement notifications**
- **Motivational messages**
- **Social interactions** (if community features are enabled)
- **Customizable notification settings**

### 🔐 Authentication & Security

- **Email/Password authentication** via Firebase
- **Google Sign-In** integration
- **Email verification** system
- **Password reset** functionality
- **Secure user data** storage
- **Firebase security rules** implementation

---

## 🛠️ Technology Stack

### Core Technologies

- **Language**: Kotlin 2.0.21
- **Minimum SDK**: Android 7.0 (API 24)
- **Target SDK**: Android 15 (API 35)
- **Build System**: Gradle (Kotlin DSL)
- **Architecture**: MVVM (Model-View-ViewModel)

### Android Components

- **Jetpack Libraries**:
  - ViewModel & LiveData
  - ViewBinding
  - Activity & Fragment KTX
  - Core KTX
  - ConstraintLayout
  - Material Components

### Firebase Services

- **Firebase Authentication**: User authentication and management
- **Cloud Firestore**: Real-time database for user data
- **Realtime Database**: Additional data storage
- **Firebase Storage**: Profile pictures and media storage
- **Firebase Analytics**: Usage analytics and insights
- **Firebase Dynamic Links**: Deep linking support

### UI/UX Libraries

- **Material Design 3**: Latest Material Design components
- **Lottie**: Beautiful JSON-based animations
- **Circular Progress Bar**: Custom progress indicators
- **Glide**: Efficient image loading and caching

### Additional Libraries

- **Google Play Services Auth**: Google Sign-In
- **Credentials API**: Modern authentication flows
- **Desugaring**: Java 8+ API support for older Android versions

---

## 📐 Architecture

FitZy follows the **MVVM (Model-View-ViewModel)** architecture pattern with a focus on separation of concerns and testability.

```
┌─────────────────────────────────────────────────┐
│                    View Layer                    │
│  (Activities, Fragments, XML Layouts)           │
└───────────────────┬─────────────────────────────┘
                    │
                    │ observes
                    ▼
┌─────────────────────────────────────────────────┐
│                ViewModel Layer                   │
│  (Business Logic, LiveData, State Management)   │
└───────────────────┬─────────────────────────────┘
                    │
                    │ interacts with
                    ▼
┌─────────────────────────────────────────────────┐
│                  Model Layer                     │
│    (Data Classes, Firebase, Repositories)       │
└─────────────────────────────────────────────────┘
```

### Key Architectural Components

- **Activities**: Host fragments and handle navigation
- **Fragments**: Display UI and observe ViewModel data
- **ViewModels**: Manage UI state and business logic
- **Data Classes**: Represent domain models
- **Firebase Integration**: Cloud data persistence

---

## 📁 Project Structure

```
FitZy/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/madcourseworkwellnest/
│   │   │   │   ├── auth/                    # Authentication flows
│   │   │   │   │   ├── LoginActivity.kt
│   │   │   │   │   ├── RegisterActivity.kt
│   │   │   │   │   ├── HeightWeightActivity.kt
│   │   │   │   │   └── MyApp.kt
│   │   │   │   ├── ui/                      # UI components
│   │   │   │   │   ├── home/               # Home fragment
│   │   │   │   │   ├── goals/              # Goals management
│   │   │   │   │   ├── trackers/           # Fitness trackers
│   │   │   │   │   │   ├── stepTracker/
│   │   │   │   │   │   ├── waterTracker/
│   │   │   │   │   │   └── sleepTracker/
│   │   │   │   │   ├── mentalHub/          # Mental wellness
│   │   │   │   │   │   ├── meditation/
│   │   │   │   │   │   └── MentalHubHomeFragment.kt
│   │   │   │   │   ├── moodJournal/        # Mood tracking
│   │   │   │   │   └── notifications/      # Notifications
│   │   │   │   ├── data/                    # Data models
│   │   │   │   ├── utils/                   # Utility classes
│   │   │   │   ├── MainActivity.kt          # Splash screen
│   │   │   │   └── HomeContainerActivity.kt # Main navigation
│   │   │   ├── res/
│   │   │   │   ├── layout/                  # XML layouts
│   │   │   │   ├── drawable/                # Vector graphics
│   │   │   │   ├── anim/                    # Animations
│   │   │   │   ├── values/                  # Styles, colors, strings
│   │   │   │   ├── menu/                    # Navigation menus
│   │   │   │   └── raw/                     # Raw resources
│   │   │   ├── assets/                      # Lottie animations
│   │   │   │   ├── splash-animation.json
│   │   │   │   ├── meditation_anim.json
│   │   │   │   └── celebrate-animation.json
│   │   │   └── AndroidManifest.xml
│   │   ├── androidTest/                     # Instrumented tests
│   │   └── test/                            # Unit tests
│   ├── build.gradle.kts                     # App-level Gradle
│   ├── google-services.json                 # Firebase config
│   └── proguard-rules.pro                   # ProGuard rules
├── gradle/
│   ├── libs.versions.toml                   # Version catalog
│   └── wrapper/
├── build.gradle.kts                         # Project-level Gradle
├── settings.gradle.kts                      # Gradle settings
└── README.md                                # This file
```

---

## 🔧 Setup & Installation

### Prerequisites

Before you begin, ensure you have the following installed:

- **Android Studio**: Hedgehog (2023.1.1) or later
- **JDK**: Java 11 or higher
- **Android SDK**: API Level 24 or higher
- **Gradle**: 8.10.0 (included in wrapper)
- **Git**: For version control

### Installation Steps

#### 1. Clone the Repository

```bash
git clone https://github.com/Yashmika5/MAD-Coursework-FitZy.git
cd MAD-Coursework-FitZy
```

#### 2. Open in Android Studio

1. Launch Android Studio
2. Select **File → Open**
3. Navigate to the cloned directory
4. Click **OK** to open the project
5. Wait for Gradle sync to complete

#### 3. Firebase Configuration

FitZy uses Firebase for backend services. You need to set up your own Firebase project:

##### 3.1 Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click **Add Project**
3. Enter project name (e.g., "FitZy")
4. Follow the setup wizard

##### 3.2 Add Android App to Firebase

1. In Firebase Console, click **Add app** and select **Android**
2. Enter package name: `com.example.madcourseworkwellnest`
3. Download `google-services.json`
4. Place the file in `app/` directory
5. Follow the Firebase setup instructions

##### 3.3 Enable Firebase Services

Enable the following services in Firebase Console:

- **Authentication**
  - Email/Password provider
  - Google Sign-In provider
- **Cloud Firestore**
  - Create database in production mode
  - Set up security rules
- **Realtime Database**
- **Storage**
  - Set up for profile pictures
- **Analytics** (optional)

##### 3.4 Configure Google Sign-In

1. In Firebase Console, go to **Authentication → Sign-in method**
2. Enable **Google** provider
3. Download updated `google-services.json`
4. Add SHA-1 fingerprint:
   ```bash
   # For debug keystore
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
5. Add the SHA-1 to Firebase project settings

#### 4. Firestore Security Rules

Set up the following security rules in Cloud Firestore:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // User profiles
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Step tracking data
    match /step_tracking/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
      match /dates/{date} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }
    
    // Water intake data
    match /water_intake/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Sleep data
    match /sleep_logs/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Mood journal entries
    match /mood_journals/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
      match /entries/{entryId} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }
    
    // Goals
    match /goals/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

#### 5. Build the Project

```bash
# Clean and build
./gradlew clean
./gradlew build

# Or in PowerShell (Windows)
.\gradlew.bat clean
.\gradlew.bat build
```

#### 6. Run the Application

1. Connect an Android device or start an emulator
2. Click **Run** (▶️) in Android Studio
3. Select your device/emulator
4. Wait for the app to install and launch

---

## 🎮 Usage Guide

### First Time Setup

1. **Launch the App**: FitZy opens with a beautiful splash screen
2. **Create Account**: 
   - Tap "Sign Up"
   - Enter email and password
   - Verify your email address
3. **Complete Profile**:
   - Enter height and weight
   - Add profile picture (optional)
   - Set your wellness goals
4. **Start Tracking**: Begin your wellness journey!

### Daily Usage

#### Tracking Steps
1. Navigate to **Trackers** tab
2. Tap **Step Counter** card
3. Grant activity recognition permission if prompted
4. Tap **Start** to begin tracking
5. View real-time statistics

#### Logging Water Intake
1. Go to **Trackers** → **Water Tracker**
2. Tap the **+** button or glass icons
3. Select drink size
4. View daily progress

#### Recording Sleep
1. Access **Trackers** → **Sleep Tracker**
2. Tap **Log Sleep**
3. Enter sleep and wake times
4. Rate sleep quality
5. Save entry

#### Mood Journaling
1. Navigate to **Mental Hub**
2. Tap **Mood Journal**
3. Select mood emoji
4. Write journal entry (optional)
5. Save to track emotional patterns

#### Meditation
1. Go to **Mental Hub** → **Meditation**
2. Choose meditation type
3. Set duration
4. Tap **Start** to begin session
5. Follow the guided meditation

### Setting Goals

1. Navigate to **Goals** tab
2. Tap **+** or **Add Goal**
3. Enter goal details:
   - Title
   - Description
   - Category
   - Target date
4. Track progress regularly
5. Celebrate when achieved!

---

## 🎨 Design Highlights

### Color Palette

FitZy uses a vibrant, wellness-focused color scheme:

- **Primary**: Blue (`#1E88E5`) - Trust and stability
- **Secondary**: Cyan (`#00BCD4`) - Energy and vitality
- **Accent**: Purple (`#9C27B0`) - Mindfulness
- **Success**: Green (`#4CAF50`) - Achievement
- **Warning**: Orange (`#FF9800`) - Attention
- **Error**: Red (`#F44336`) - Alerts

### Animations

- **Lottie Animations**: Smooth, vector-based animations
  - Splash screen animation
  - Meditation animations
  - Success/celebration animations
  - Loading indicators
  
- **Custom Transitions**:
  - Slide in/out animations for fragments
  - Fade animations for dialogs
  - Smooth bottom sheet presentations

### Material Design Components

- Bottom navigation with custom styling
- Floating Action Button (FAB)
- Cards with elevation
- Bottom sheets for contextual actions
- Chips for tags and filters
- Circular progress indicators

---

## 🔒 Permissions

FitZy requires the following permissions:

| Permission | Purpose | Required |
|------------|---------|----------|
| `INTERNET` | Firebase sync, authentication | Yes |
| `ACTIVITY_RECOGNITION` | Step counting | Yes (for step tracker) |
| `BODY_SENSORS` | Heart rate (future feature) | Optional |
| `CAMERA` | Profile picture capture | Optional |
| `READ_MEDIA_IMAGES` | Profile picture selection | Optional |
| `WRITE_EXTERNAL_STORAGE` | Save data (API ≤ 28) | Optional |
| `READ_EXTERNAL_STORAGE` | Read images (API ≤ 32) | Optional |

All permissions are requested at runtime with proper explanations.

---

## 📊 Data Models

### User Profile
```kotlin
data class User(
    val uid: String,
    val email: String,
    val displayName: String?,
    val photoUrl: String?,
    val height: Double?,
    val weight: Double?,
    val age: Int?,
    val gender: String?,
    val createdAt: Timestamp
)
```

### Step Data
```kotlin
data class StepData(
    val date: String,
    val steps: Int,
    val goal: Int,
    val calories: Double,
    val distance: Double,
    val activeMinutes: Int
)
```

### Mood Entry
```kotlin
data class MoodEntry(
    val id: String,
    val userId: String,
    val mood: Int, // 1-5 rating
    val note: String?,
    val date: Timestamp,
    val tags: List<String>?
)
```

### Sleep Log
```kotlin
data class SleepLog(
    val id: String,
    val userId: String,
    val sleepTime: Timestamp,
    val wakeTime: Timestamp,
    val duration: Double, // hours
    val quality: Int, // 1-5 rating
    val date: String
)
```

---

## 🧪 Testing

### Unit Tests

Run unit tests:
```bash
./gradlew test
```

### Instrumented Tests

Run instrumented tests:
```bash
./gradlew connectedAndroidTest
```

### Test Coverage

FitZy includes tests for:
- ViewModel logic
- Data validation
- Firebase integration
- UI components

---

## 🚀 Building for Production

### Generate Signed APK

1. **Create Keystore** (first time only):
   ```bash
   keytool -genkey -v -keystore fitzy-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias fitzy
   ```

2. **Configure Signing** in `app/build.gradle.kts`:
   ```kotlin
   signingConfigs {
       create("release") {
           storeFile = file("../fitzy-release-key.jks")
           storePassword = System.getenv("KEYSTORE_PASSWORD")
           keyAlias = "fitzy"
           keyPassword = System.getenv("KEY_PASSWORD")
       }
   }
   ```

3. **Build Release APK**:
   ```bash
   ./gradlew assembleRelease
   ```

### Generate AAB for Play Store

```bash
./gradlew bundleRelease
```

Output: `app/build/outputs/bundle/release/app-release.aab`

---

## 📱 Screenshots

### Home Screen
Beautiful dashboard with quick access to all features.

### Step Tracker
Real-time step counting with detailed statistics.

### Mood Journal
Track your emotional well-being with a visual calendar.

### Meditation Center
Guided meditation sessions with calming animations.

### Sleep Tracker
Comprehensive sleep logging and analysis.

### Water Tracker
Intuitive water intake monitoring with progress indicators.

---

## 🐛 Known Issues

- [ ] Step counter may need calibration on some devices
- [ ] Background tracking requires battery optimization exemption
- [ ] Dark mode not fully implemented across all screens

---

## 🗺️ Roadmap

### Version 1.1 (Planned)
- [ ] Social features (friend connections, challenges)
- [ ] Nutrition tracking
- [ ] Workout plans and exercise library
- [ ] Integration with wearable devices
- [ ] Custom meditation sessions

### Version 1.2 (Future)
- [ ] AI-powered wellness recommendations
- [ ] Voice-guided meditation
- [ ] Health reports export (PDF)
- [ ] Apple Health / Google Fit integration
- [ ] Multiple language support

### Version 2.0 (Vision)
- [ ] Community challenges and leaderboards
- [ ] Professional wellness coach integration
- [ ] Advanced analytics with ML insights
- [ ] Subscription-based premium features
- [ ] Cross-platform sync (iOS, Web)

---

## 🤝 Contributing

We welcome contributions to FitZy! Here's how you can help:

### Ways to Contribute

1. **Report Bugs**: Open an issue with detailed information
2. **Suggest Features**: Share your ideas for improvements
3. **Submit Pull Requests**: Fix bugs or add new features
4. **Improve Documentation**: Help make our docs better
5. **Share Feedback**: Tell us about your experience

### Contribution Guidelines

1. **Fork the Repository**
   ```bash
   git clone https://github.com/Yashmika5/MAD-Coursework-FitZy.git
   cd MAD-Coursework-FitZy
   git checkout -b feature/your-feature-name
   ```

2. **Make Your Changes**
   - Follow Kotlin coding conventions
   - Write clean, documented code
   - Add tests for new features
   - Update documentation as needed

3. **Test Your Changes**
   ```bash
   ./gradlew test
   ./gradlew connectedAndroidTest
   ```

4. **Commit and Push**
   ```bash
   git add .
   git commit -m "feat: Add your feature description"
   git push origin feature/your-feature-name
   ```

5. **Create Pull Request**
   - Provide detailed description
   - Reference related issues
   - Wait for review

### Code Style

- Follow [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use meaningful variable and function names
- Comment complex logic
- Keep functions small and focused
- Use MVVM architecture pattern

---

## 📄 License

This project is licensed under the MIT License - see below for details:

```
MIT License

Copyright (c) 2025 FitZy Team

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## 👥 Authors & Contributors

### Core Team

- **Lead Developer**: [Yashmika5](https://github.com/Yashmika5)
- **UI/UX Designer**: FitZy Team
- **Backend Developer**: FitZy Team

### Special Thanks

- Firebase team for excellent documentation
- Lottie team for beautiful animations
- Material Design team for design guidelines
- Android development community

---

## 📞 Support & Contact

### Get Help

- **Documentation**: Read this README and inline code docs
- **Issues**: Check [GitHub Issues](https://github.com/Yashmika5/MAD-Coursework-FitZy/issues)
- **Discussions**: Join [GitHub Discussions](https://github.com/Yashmika5/MAD-Coursework-FitZy/discussions)

### Contact Information

- **Email**: gajinduyashmika5@gmail.com


### Bug Reports

Found a bug? Please include:
- Device model and Android version
- App version
- Steps to reproduce
- Expected vs actual behavior
- Screenshots if applicable

---

## 🙏 Acknowledgments

### Open Source Libraries

FitZy is built on top of amazing open-source libraries:

- **Firebase**: Backend infrastructure
- **Lottie**: Animation library by Airbnb
- **Glide**: Image loading by Bumptech
- **Material Components**: Google's design system
- **Kotlin**: JetBrains programming language
- **CircularProgressBar**: By mikhaellopez

### Inspiration

FitZy draws inspiration from:
- Apple Health
- Google Fit
- Headspace
- MyFitnessPal
- Calm

### Resources

- [Android Developers](https://developer.android.com/)
- [Firebase Documentation](https://firebase.google.com/docs)
- [Material Design](https://material.io/)
- [Kotlin Documentation](https://kotlinlang.org/docs/)

---

## 📈 Stats

![GitHub stars](https://img.shields.io/github/stars/Yashmika5/MAD-Coursework-FitZy)
![GitHub forks](https://img.shields.io/github/forks/Yashmika5/MAD-Coursework-FitZy)
![GitHub issues](https://img.shields.io/github/issues/Yashmika5/MAD-Coursework-FitZy)
![GitHub pull requests](https://img.shields.io/github/issues-pr/Yashmika5/MAD-Coursework-FitZy)
![GitHub last commit](https://img.shields.io/github/last-commit/Yashmika5/MAD-Coursework-FitZy)
![GitHub repo size](https://img.shields.io/github/repo-size/Yashmika5/MAD-Coursework-FitZy)

---

## 💡 FAQ

### Q: Is FitZy free to use?
**A**: Yes! FitZy is completely free and open-source.

### Q: Does FitZy work offline?
**A**: Some features work offline, but sync requires internet connection.

### Q: How accurate is the step counter?
**A**: Accuracy depends on your device's sensors. Most modern phones are 90%+ accurate.

### Q: Can I export my data?
**A**: Data export feature is planned for version 1.2.

### Q: Is my data secure?
**A**: Yes! All data is encrypted and stored securely in Firebase with proper security rules.

### Q: Which Android versions are supported?
**A**: Android 7.0 (API 24) and above.

### Q: Can I use FitZy on tablets?
**A**: Yes! FitZy adapts to different screen sizes.

### Q: How do I reset my password?
**A**: Use the "Forgot Password" link on the login screen.

---

## 🎯 Quick Links

- [Installation Guide](#-setup--installation)
- [Features Overview](#-features)
- [Architecture](#-architecture)
- [Contributing](#-contributing)
- [License](#-license)
- [Support](#-support--contact)

---

<div align="center">

### Made with ❤️ by the FitZy Team

**Start your wellness journey today with FitZy!**

[Download App](#) | [View Demo](#) | [Report Bug](https://github.com/Yashmika5/MAD-Coursework-FitZy/issues) | [Request Feature](https://github.com/Yashmika5/MAD-Coursework-FitZy/issues)

---

⭐ **Star this repo if you find it helpful!** ⭐

</div>

---

## 📝 Changelog

### Version 1.0.0 (Current)
- ✅ Initial release
- ✅ Step tracking with real-time updates
- ✅ Water intake monitoring
- ✅ Sleep logging and analysis
- ✅ Mood journal with calendar view
- ✅ Guided meditation sessions
- ✅ Goal management system
- ✅ Firebase authentication
- ✅ Profile management
- ✅ Beautiful Material Design UI
- ✅ Lottie animations

---

**Last Updated**: December 2, 2025  
**Version**: 1.0.0  
**Status**: Active Development 🚀
