# HeartCare AI — Heart Disease Risk Detection System

**HeartCare AI** is a modern, preventive cardiovascular risk screening Android application built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase**, and a validated **11-feature standardized Logistic Regression** machine learning model.

Inspired by the clinical clarity of established tools such as the ACC CVD Risk Estimator Plus and ESC CVD Risk calculators, HeartCare AI pairs a calm white, light-blue, and deep clinical teal interface with transparent statistical risk estimation, longitudinal vitals tracking, doctor-ready PDF exports, and optional AI-powered plain-language education.

> **Important Medical Disclaimer**
> HeartCare AI provides **statistical screening estimates for educational purposes only**. It does **not** diagnose heart disease, replace clinical evaluation, or prescribe medications. If you are experiencing active chest pain or pressure, severe shortness of breath, sudden dizziness, fainting, or cold sweats, **call emergency services immediately**.

---

## Key Features

### 1. Secure Authentication & Private Profiles
- **Google Sign-In via Jetpack Credential Manager** (`GetSignInWithGoogleOption` with silent auto sign-in via `GetGoogleIdOption`).
- Per-user cloud isolation in **Firebase Firestore** under `/users/{userId}` with strict zero-trust security rules.
- Editable patient profile storing name, birth year, gender, blood group, primary physician/cardiologist, and emergency contact details.
- Clean, non-cancellable sign-out that clears Credential Manager state and detaches active listeners safely.

### 2. Executive Patient Dashboard
- Personalized greeting with quick access to patient profile and urgent symptom safety guidance.
- Elevated **Start New Heart Assessment** hero banner.
- Quick stats summary strip showing latest risk category, resting blood pressure, resting heart rate, and total assessments.
- **Latest Heart Assessment** card with an animated radial risk gauge, horizontal risk spectrum scale, and one-tap drill-down to the full report.
- **Interactive Charts** powered by Compose `Canvas`:
  - Smooth risk estimate trend line with 35% (Moderate) and 65% (High) reference guides.
  - Blood pressure trend chart (Systolic & Diastolic) with gradient area fills and a 120 mmHg reference line.
- One-tap **Log Blood Pressure & Heart Rate** modal and **Load Sample Test Records** utility for exploring trends immediately.

### 3. Guided 3-Step Heart Risk Assessment
Collects all **11 validated clinical parameters** with plain-English instructions and real-time input bounds validation:

| Step | Parameters Collected | Valid Range / Options |
| :--- | :--- | :--- |
| **1. Safety & Basics** | Urgent Symptom Triage | Active chest pain, severe breathlessness, fainting |
| | Age | 18–110 years |
| | Biological Sex | Male / Female |
| | Chest Pain Pattern | Typical Angina, Atypical Angina, Non-Anginal, Asymptomatic |
| **2. Vitals & Labs** | Resting Systolic Blood Pressure | 70–260 mmHg |
| | Serum Cholesterol | 80–650 mg/dL |
| | Maximum Heart Rate Achieved | 50–240 bpm |
| | Fasting Blood Sugar > 120 mg/dL | Yes / No |
| **3. ECG & Exercise** | Resting ECG Result | Normal, ST-T Abnormality, LV Hypertrophy |
| | Exercise-Induced Angina | Yes / No |
| | ST Depression (`Oldpeak`) | 0.0–8.0 mm |
| | Peak Exercise ST Slope | Upsloping, Flat, Downsloping |

Selecting any active urgent symptom immediately triggers an **Emergency Medical Care Warning Dialog** with a one-tap emergency dialer action (`tel:911`).

### 4. Validated Machine Learning Integration (`Cleveland-11`)
Located in `app/src/main/java/com/example/ml/HeartRiskModel.kt`, predictions run deterministically on-device using a **standardized 11-feature Logistic Regression** model derived from UCI Cleveland / Statlog heart disease cohort statistics:

$$z = \beta_0 + 0.68 \sum_{i=1}^{11} \beta_i \frac{x_i - \mu_i}{\sigma_i}, \qquad P = \frac{1}{1 + e^{-z}}$$

- **Zero random or hardcoded predictions**: every probability and risk category (`LOW < 35%`, `MODERATE 35–64%`, `HIGH ≥ 65%`) is computed directly from the user's entered measurements.
- **Transparent explainability**: computes exact per-feature log-odds contributions ($\beta_i \cdot z_i$) and renders them as visual bars showing which markers raise vs. lower the estimated risk.

### 5. Results, AI Education & PDF Export
- Animated radial risk gauge, horizontal risk spectrum marker, and clinical parameters summary table.
- **Plain-Language AI Explanation** powered by **Firebase AI Logic** (`gemini-4-hydrogen` with automatic failover to `gemini-3.5-flash-lite`) protected by Firebase App Check. Responses are strictly constrained to educational screening summaries, healthy habits, and questions to ask a doctor.
- **Native PDF Report Export** via Android `PdfDocument` and `FileProvider` (no broad storage permissions required) for saving, printing, or sharing with a physician.

### 6. History, Education & Adaptive Design
- **History** screen with segmented **Assessments** and **BP & Heart Rate** tabs, risk-level filter chips, PDF re-export, and delete confirmations.
- **Heart Health Guide** with emergency warning signs, expandable lifestyle & exercise guidance (nutrition, aerobic movement, vitals awareness, sleep & stress), doctor consultation checklist, and model limitations/privacy disclosure.
- **Adaptive layouts** using `BoxWithConstraints`: bottom `NavigationBar` on compact phones, switching cleanly to a side `NavigationRail` on tablets, foldables, and desktop-sized windows (`>= 600.dp`).

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material Design 3 |
| **Typography** | Bundled Google Fonts (`Plus Jakarta Sans`, `Inter`) |
| **Architecture** | MVVM (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`) |
| **Navigation** | Navigation Compose (`NavHost` + adaptive `NavigationBar`/`NavigationRail`) |
| **Backend & Sync** | Firebase Firestore (Enterprise named database) & Firebase Auth |
| **Security** | Zero-trust `firestore.rules` + Firebase App Check |
| **Machine Learning** | On-device standardized Logistic Regression (`HeartRiskModel.kt`) |
| **Generative AI** | Firebase AI Logic (`gemini-4-hydrogen` → `gemini-3.5-flash-lite` failover) |
| **Charts** | Custom Jetpack Compose `Canvas` (cubic Bezier curves & radial gauge) |
| **PDF Export** | Android `PdfDocument` + `FileProvider` |

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # App Check init, edge-to-edge, Auth gate & adaptive nav shell
├── data/
│   ├── model/Models.kt              # Firestore data models & clinical enums
│   └── firebase/
│       ├── AppCheckInit.kt          # Debug/Release Firebase App Check configuration
│       ├── AuthHelper.kt            # Credential Manager Google Sign-In & NonCancellable sign-out
│       ├── FirestoreErrorHandler.kt # Structured JSON error logger
│       ├── HeartAiService.kt        # Streaming Firebase AI Logic service with failover
│       └── HeartCareRepository.kt   # User-scoped Firestore CRUD & sample test data loader
├── ml/
│   └── HeartRiskModel.kt            # 11-feature standardized Logistic Regression engine
├── ui/
│   ├── components/
│   │   ├── Charts.kt                # Animated gauge, risk spectrum, Bezier BP & risk charts, factor bars
│   │   └── CommonComponents.kt      # Badges, disclaimer banner, emergency modal, log vitals modal
│   ├── screens/
│   │   ├── AuthScreen.kt            # Welcome & Google Sign-In screen
│   │   ├── DashboardScreen.kt       # Home dashboard, hero banner, stats, charts & recent reports
│   │   ├── AssessmentScreen.kt      # 3-step guided clinical wizard & safety triage
│   │   ├── ResultScreen.kt          # Risk breakdown, AI explanation, parameter table & PDF export
│   │   ├── HistoryScreen.kt         # Filterable assessments & BP/HR logs
│   │   ├── LearnScreen.kt           # Emergency signs, lifestyle education & consultation checklist
│   │   └── ProfileScreen.kt         # Patient profile editor, demo data & logout
│   ├── theme/                       # Material 3 Color, Type & Shape tokens
│   └── viewmodel/
│       └── HeartCareViewModel.kt    # Auth-scoped StateFlows & state actions
└── util/
    └── PdfReportExporter.kt         # Zero-permission A4 PDF report generator & share sheet

firebase-blueprint.json              # Firestore entity & path blueprint
firestore.rules                      # Zero-trust per-user security rules
firestore.test.js                    # Automated rules verification suite
firebase.json                        # Single-database Firestore emulator config
```

---

## Data Privacy & Security Rules

All records are isolated under `/users/{userId}` with strict schema enforcement in `firestore.rules`:
- **Unauthenticated access**: denied across all collections.
- **Cross-user access**: blocked (`request.auth.uid == userId`).
- **Clinical integrity**: assessment ML scores, parameters, and `createdAt` timestamps are immutable after creation (only the optional `aiInsight` educational field and `updatedAt` can be updated).
- **Vital logs**: immutable once recorded (create/read/delete only).
- **Bounds & keys**: strict `hasAll` / `hasOnly` allowlists, type validation, numeric clinical range checks, and server-side timestamps (`<= request.time`).

Run the local security rules verification suite against the Firestore emulator:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## Building & Running

1. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are present (provisioned via Firebase setup).
2. Build the debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. On first launch, sign in with Google. You can either complete a new 3-step heart risk assessment right away or tap **Load Sample Test Records** on the dashboard/profile screen to explore charts, history filtering, and PDF export with realistic sample data.

---

## Model Limitations
- Statistical screening models cannot capture genetics, advanced cardiac imaging, coronary calcium scores, longitudinal medication effects, or acute clinical exams.
- Always treat output probabilities as an informative starting point for a conversation with a qualified healthcare professional.
