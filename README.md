# 💧 AquaTrack – Smart Hydration Companion

<p align="center">

**A smarter way to stay hydrated, build healthy habits, and track your daily water intake.**

</p>

AquaTrack is a smart hydration-tracking Android application designed to help users maintain healthy water-drinking habits through personalized daily goals, hydration analytics, intelligent reminders, gamification, and an AI-powered assistant.

Built using **Kotlin, Jetpack Compose, Firebase, and modern Android development practices**, AquaTrack combines an intuitive interface with personalized hydration insights and habit-building features.

---

## ✨ Key Features

### 💧 1. Smart Water Intake Tracking
- Record daily water consumption in millilitres (ML) or fluid ounces (FL OZ).
- Add, edit, and delete water-intake records.
- Add optional notes to individual entries.
- Monitor daily hydration progress against personalized goals.
- Undo the most recently added water entry.

### 📊 2. Hydration Analytics and Insights
- Track daily, weekly, and monthly hydration patterns.
- Calculate daily water consumption and goal completion percentages.
- Monitor hydration streaks and completed goal days.
- Identify highest and lowest hydration days.
- Visualize hourly water consumption patterns.

### 🌱 3. Virtual Garden and Gamification
- Grow a virtual plant through consistent hydration habits.
- Earn achievement points by completing hydration milestones.
- Unlock achievements based on drinking progress.
- Track plant growth stages and progress.
- Complete hydration challenges to encourage consistency.

### 🤖 4. Aqua AI Assistant
- Interact with an AI-powered hydration assistant.
- Ask questions about daily water intake.
- Understand weekly hydration averages.
- Check hydration streaks and daily goal progress.
- Receive conversational hydration-related assistance.

### ⏰ 5. Smart Hydration Reminders
- Configure personalized hydration reminders.
- Set reminder intervals.
- Customize reminder start and end times.
- Pause or enable reminders.
- Configure wake-up and sleep schedules.

### 🌤️ 6. Weather-Based Hydration Suggestions
- Retrieve local weather information using OpenWeatherMap.
- Configure a preferred city.
- Provide temperature-based hydration suggestions when weather integration is enabled.

### 🎯 7. Focus Mode
- Create structured focus sessions.
- Select Study, Work, or Meeting modes.
- Set session durations.
- Pause and resume active sessions.
- Track completed focus sessions.

### 👤 8. User Profile and Settings
- Google Sign-In authentication.
- Guest mode for users who do not want to sign in.
- Customize daily hydration goals.
- Switch between ML and FL OZ.
- Configure Light, Dark, and System themes.
- Manage application preferences.
- Export and share hydration records as CSV.
- Reset application data.

---

## 🛠️ Technology Stack

| Category | Technologies |
|---|---|
| Programming Language | Kotlin |
| UI Framework | Jetpack Compose |
| UI Components | Material 3 |
| Architecture | MVVM, Repository Pattern |
| Navigation | Navigation Compose |
| State Management | StateFlow, Kotlin Coroutines |
| Local Database | Room Database |
| Preferences | DataStore |
| Authentication | Firebase Authentication |
| Google Authentication | Credential Manager, Google Identity |
| Cloud Database | Cloud Firestore |
| AI Integration | Firebase AI |
| Weather API | OpenWeatherMap |
| Networking | Retrofit, OkHttp |
| JSON Serialization | Moshi |
| Application Security | Firebase App Check |
| Dependency Injection | ViewModel Factory / Manual Dependency Provision |
| Build System | Gradle Kotlin DSL |
| Testing | JUnit, Robolectric, Firebase Rules Testing |

---

## 🏗️ System Architecture

AquaTrack follows the **Model-View-ViewModel (MVVM)** architecture combined with the Repository Pattern.

The application separates UI components, business logic, and data operations to improve maintainability, scalability, and testability.

### Architecture Overview

```text
                 AQUATRACK
                     |
          PRESENTATION LAYER
                     |
        +------------+------------+
        |            |            |
     Dashboard    History      Insights
        |            |            |
     Garden      Profile      Aqua AI
        |            |            |
        +------------+------------+
                     |
                 VIEWMODEL
                     |
             AquaTrackViewModel
                     |
              DOMAIN LAYER
                     |
        +------------+------------+
        |                         |
 HydrationCalculator        AchievementEngine
        |                         |
        +------------+------------+
                     |
                  DATA LAYER
                     |
             HydrationRepository
                     |
          +----------+----------+
          |                     |
      LOCAL STORAGE        CLOUD SERVICES
          |                     |
     Room Database         Firebase
     DataStore             Firestore
                           Authentication
                           Firebase AI
          |
     EXTERNAL SERVICES
          |
     OpenWeatherMap API
```

### Architectural Components

**1. Presentation Layer**

Built using Jetpack Compose and Material 3. It contains application screens, navigation, UI components, and state-driven rendering.

**2. ViewModel Layer**

`AquaTrackViewModel` manages application state and coordinates interactions between the UI, domain logic, and repositories. It exposes UI data through StateFlow.

**3. Domain Layer**

Contains application-specific business logic.

- `HydrationCalculator`: Calculates water intake, hydration percentages, streaks, and analytics.
- `AchievementEngine`: Evaluates achievements, hydration challenges, and virtual plant progress.
- Domain models: Represent hydration records, user settings, achievements, and focus sessions.

**4. Data Layer**

The repository layer manages data operations and abstracts the underlying storage mechanisms.

- `HydrationRepository`: Handles hydration records, settings, achievements, focus sessions, and plant progress.
- `AquaAiRepository`: Handles AI assistant interactions.
- `WeatherRepository`: Handles weather information retrieval.
- `FirestoreRepository`: Handles cloud database operations.

**5. Storage Layer**

- Room Database: Local persistence.
- DataStore: Local user preferences and guest-mode settings.
- Cloud Firestore: Cloud persistence for authenticated users.

---

## 📁 Project Structure

The following is the logical package organization based on the application's source references and configuration.

```text
AquaTrack/
│
├── app/
│   ├── build.gradle.kts
│   │
│   └── src/
│       ├── main/
│       │   ├── java/com/example/
│       │   │   │
│       │   │   ├── MainActivity.kt
│       │   │   │
│       │   │   ├── data/
│       │   │   │   ├── ai/
│       │   │   │   ├── auth/
│       │   │   │   ├── firebase/
│       │   │   │   ├── local/
│       │   │   │   ├── repository/
│       │   │   │   └── weather/
│       │   │   │
│       │   │   ├── domain/
│       │   │   │   ├── model/
│       │   │   │   ├── HydrationCalculator.kt
│       │   │   │   └── AchievementEngine.kt
│       │   │   │
│       │   │   ├── notifications/
│       │   │   │
│       │   │   └── ui/
│       │   │       ├── screens/
│       │   │       ├── theme/
│       │   │       └── AquaTrackViewModel.kt
│       │   │
│       │   └── AndroidManifest.xml
│       │
│       └── test/
│
├── gradle/
│   └── libs.versions.toml
│
├── .env.example
├── .gitignore
├── build.gradle.kts
├── settings.gradle.kts
│
├── firebase.json
├── firebase-blueprint.json
├── firestore.rules
├── firestore.test.js
│
└── README.md
```

*Note: This is a logical package map, not a verified exhaustive filesystem listing.*

---

## 🔄 Application Workflow

### 1. User Authentication

When the application launches:

1. The splash screen is displayed.
2. The application checks the user's onboarding status.
3. Users can continue as guests or authenticate using Google Sign-In.
4. User settings and hydration goals are initialized.
5. The dashboard is displayed.

### 2. Water Intake Management

1. The user enters the quantity of water consumed.
2. The application validates the entered amount.
3. The hydration repository saves the record locally.
4. Authenticated users also synchronize the record with Firestore.
5. The ViewModel updates the application state.
6. The dashboard reflects the updated hydration progress.

### 3. Analytics Processing

1. Hydration records are collected from the repository.
2. The HydrationCalculator processes the records.
3. Daily, weekly, and monthly statistics are generated.
4. AchievementEngine evaluates milestones and plant growth.
5. Updated results are delivered to the UI through StateFlow.

### 4. AI Assistant Workflow

1. The user enters a question in Aqua AI.
2. The ViewModel processes the message.
3. AquaAiRepository handles the AI interaction.
4. The assistant response is displayed in the application.

---

## 🗄️ Database Design

AquaTrack uses Cloud Firestore for authenticated users and Room for local persistence.

The Firestore database follows a user-specific document structure.

### Firestore Collection Structure

```text
users/
  |
  └── {userId}/
       |
       ├── water_intake/
       │    └── {intakeId}
       │
       ├── settings/
       │    └── preferences
       │
       ├── achievements/
       │    └── {achievementId}
       │
       ├── focus_sessions/
       │    └── {sessionId}
       │
       └── plant/
            └── progress
```

### Main Data Models

| Collection | Purpose |
|---|---|
| water_intake | Stores individual water consumption records |
| settings/preferences | Stores user preferences and hydration goals |
| achievements | Stores unlocked achievements and points |
| focus_sessions | Stores focus session information |
| plant/progress | Stores virtual plant growth information |

### Security Rules

Firestore security rules enforce:

- Authenticated access to protected user data.
- User-specific document ownership.
- Prevention of unauthorized cross-user access.
- Validation of incoming data.
- Restrictions on invalid hydration quantities.
- Protection of immutable creation timestamps.
- Validation of user settings and achievement records.

---

## ⚙️ Installation and Setup

### Prerequisites

Before running AquaTrack, install:

- Android Studio
- JDK 11 or compatible Gradle-supported JDK
- Android SDK
- Android SDK Platform 36
- Firebase account
- Git

### Step 1: Clone the Repository

```bash
git clone https://github.com/Aritra16162/aqua-tracker.git
```

Navigate into the project:

```bash
cd aqua-tracker
```

### Step 2: Open the Project

1. Launch Android Studio.
2. Select Open Project.
3. Choose the cloned `aqua-tracker` directory.
4. Allow Gradle to synchronize dependencies.

### Step 3: Configure Firebase

1. Create a Firebase project.
2. Register the Android application using its application ID.
3. Configure Firebase Authentication.
4. Enable Google Sign-In.
5. Create a Cloud Firestore database.
6. Apply the provided `firestore.rules`.
7. Configure Firebase App Check.
8. Add your Firebase Android configuration file (`google-services.json`) in the appropriate app directory.

The application uses Firebase Authentication and Cloud Firestore for authenticated-user functionality.

### Step 4: Configure Weather API (Optional)

Create a `.env` file in the project root using `.env.example` as a reference.

```env
WEATHER_API_KEY=YOUR_OPENWEATHERMAP_API_KEY
```

Alternatively, configure the secret through the Android Studio/AI Studio Secrets configuration supported by the project.

Weather integration is optional. Without the API key, temperature-based hydration suggestions remain unavailable.

### Step 5: Run the Application

Connect an Android device or start an emulator.

Run:

```bash
./gradlew assembleDebug
```

On Windows:

```bash
gradlew.bat assembleDebug
```

Alternatively, click the Run button in Android Studio.

---

## 🧪 Testing

AquaTrack includes unit testing, Android testing, and Firebase security rules testing dependencies.

### Android Tests

Run unit tests:

```bash
./gradlew test
```

Run instrumented tests:

```bash
./gradlew connectedAndroidTest
```

### Firestore Security Rules Tests

The repository includes `firestore.test.js`, which uses:

- Firebase Rules Unit Testing
- Node.js Test Runner
- Firestore Emulator

The tests cover:

- Unauthenticated access restrictions.
- Valid and invalid hydration records.
- User-specific data isolation.
- Achievement validation.
- Plant progress validation.
- Focus session validation.

Start the Firestore emulator using the Firebase CLI:

```bash
firebase emulators:start --only firestore
```

Run the security rules tests in a separate terminal:

```bash
node --test firestore.test.js
```

Ensure the Firebase testing dependencies are installed before running these tests.

---

## 🔐 Security and Privacy

AquaTrack uses Firebase Authentication to identify signed-in users and Firebase App Check to help protect backend resources.

Its Firestore rules implement user-level access restrictions so that users can only access their own protected records.

The application also validates incoming hydration records and settings against defined constraints.

**Important:** API keys, signing credentials, and other private configuration values should never be committed to the public repository.

---

## 🚀 Future Enhancements

Potential improvements include:

- More personalized hydration recommendations.
- Advanced AI-powered hydration insights.
- Integration with wearable devices and health platforms.
- Improved offline-to-cloud synchronization.
- More detailed hydration visualizations.
- Customizable plant themes and achievements.
- Additional health and activity integrations.

---

## 👨‍💻 Author

**Aritra Dasgupta**

- GitHub: [@Aritra16162](https://github.com/Aritra16162)
- Project: [AquaTrack](https://github.com/Aritra16162/aqua-tracker)

---

## 📄 License

No explicit open-source license is currently specified in this repository. All rights are reserved by the repository owner unless a license is added.

---

<p align="center">

**Stay Hydrated. Stay Healthy. Grow Every Day. 💧🌱**

</p>
