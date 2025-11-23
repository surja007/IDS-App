# Android IDS - Intrusion Detection System

## Overview
A comprehensive Android-based Intrusion Detection System implementing signature-based and anomaly-based detection using Machine Learning models (Random Forest, SVM, DNN).

## Features
- **Data Capture Module**: Network/system log simulation and dataset import (CSV/PCAP)
- **Preprocessing & Normalization**: Data cleaning, redundancy removal, MinMax normalization
- **Feature Extraction**: IP, protocol, packet size, connection duration, flags, anomalies
- **Detection Engine**: Signature-based + ML-based anomaly detection
- **ML Models**: Random Forest, SVM, Dense Neural Network
- **Alerting System**: Real-time alerts, push notifications, email/SMS
- **Automated Response**: Auto-block malicious IPs, traffic suspension
- **Logging System**: Complete event logging with Room DB
- **Visualization Dashboard**: Real-time charts, attack analytics, model metrics
- **AI Chatbot**: Gemini 2.5 Pro integration for threat assistance

## Architecture
- **Frontend**: Jetpack Compose (Android)
- **Backend**: Ktor Server
- **Database**: Room DB
- **ML Framework**: TensorFlow Lite + KotlinDL
- **AI**: Gemini API

## Project Structure
```
├── app/                          # Android Application
│   ├── src/main/
│   │   ├── java/com/ids/
│   │   │   ├── ui/              # Compose UI screens
│   │   │   ├── data/            # Room DB, repositories
│   │   │   ├── domain/          # Business logic
│   │   │   ├── ml/              # ML models & inference
│   │   │   ├── network/         # Ktor client
│   │   │   └── utils/           # Utilities
│   │   └── res/                 # Resources
├── backend/                      # Ktor Backend
│   ├── src/main/kotlin/
│   │   ├── routes/              # API routes
│   │   ├── models/              # Data models
│   │   ├── ml/                  # ML training & inference
│   │   └── services/            # Business services
└── shared/                       # Shared models
```

## Setup Instructions

### Prerequisites
- Android Studio Hedgehog or later
- JDK 17+
- Kotlin 1.9+
- Gradle 8.0+

### Backend Setup
```bash
cd backend
./gradlew run
```
Backend runs on: `http://localhost:8080`

### Android App Setup
1. Open project in Android Studio
2. Sync Gradle
3. Set up API key:
   ```bash
   # Copy the template
   cp local.properties.example local.properties
   
   # Edit local.properties and add your Gemini API key
   # Get your key from: https://makersuite.google.com/app/apikey
   GEMINI_API_KEY=your_actual_api_key_here
   ```
   **⚠️ IMPORTANT: Never commit local.properties to git!**
4. Run app on device/emulator

## API Endpoints
- `POST /predict` - Predict traffic classification
- `POST /trainModel` - Train ML models
- `GET /getLogs` - Retrieve detection logs
- `POST /addBlock` - Block malicious IP
- `GET /alerts` - Get active alerts
- `GET /analytics` - Get attack analytics
- `POST /chatbot` - AI chatbot interaction

## Datasets Supported
- NSL-KDD
- CICIDS2017
- Custom CSV/PCAP files

## ML Models Performance
- Random Forest: High accuracy, fast inference
- SVM: Good for binary classification
- DNN: Best for complex patterns

## Metrics Tracked
- Accuracy
- Precision
- Recall
- False Positive Rate
- F1 Score

## Build Instructions
```bash
# Build backend
cd backend
./gradlew build

# Build Android app
cd app
./gradlew assembleDebug
```

## Testing
```bash
# Backend tests
cd backend
./gradlew test

# Android tests
cd app
./gradlew test
./gradlew connectedAndroidTest
```

