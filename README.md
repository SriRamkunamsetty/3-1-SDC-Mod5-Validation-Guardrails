# 🛡️ Validation Guardrails Playground for Android

An interactive, developer-first diagnostic sandbox built using **Kotlin**, **Jetpack Compose**, and **Room SQLite**, showcasing strict Input/Output Validation Guardrails and automatic Self-Healing loops during **Gemini LLM Tool Calling (Function Calling)**.

This application demonstrates how to wrap unstructured AI interactions in compile-safe, schema-guaranteed boundaries—preventing type coercion issues, missing parameters, invalid formats, or logical runtime errors in production agent pipelines.

---

## 🎨 Visual Aesthetics (Professional Polish Theme)

The user interface implements the **Professional Polish** theme with a beautiful, high-contrast light slate color scheme optimized for visual clarity, structured telemetry, and diagnostic tracing:
*   **Aesthetic Palette**:
    *   **Background Canvas**: `#F7F9FF` (clean, low-eye-strain diagnostic slate)
    *   **Surface Accents & Indicators**: `#D3E3FD` (light blue dynamic Material 3 highlights)
    *   **High-Contrast Text**: `#041E49` (deep navy blue headings and body labels)
    *   **Primary Action Theme**: `#004A77` (focused, professional navy for buttons and active states)
    *   **Secondary Wells**: `#F3F4F9` (cool gray background for card groups)
*   **Active Schema Inspector**: Inspects target tool parameters, types, required flags, and regex/enum rules directly from a collapsible card.
*   **Preset Target Prompts**: Curated prompts crafted to trigger specific validation errors (e.g., requesting 12 forecast days when maximum is 7, or paying a negative amount).
*   **Realtime Log Console**: A chronological, color-coded stepper timeline tracing user input ➔ model response ➔ guardrail intercept ➔ correction feedback ➔ self-healing execution ➔ final user answer.
*   **Raw JSON Inspector**: Allows developers to expand any log step to view the raw Gemini HTTP request/response payloads in a styled mono-spaced code viewer.

---

## 🏗️ Codebase Architecture & Structure

To ensure maximum maintainability, readability, and clean separation of concerns, the codebase strictly adheres to the **MVVM (Model-View-ViewModel)** and **Repository** patterns:

```
app/src/main/java/com/example/
│
├── MainActivity.kt                  # App Entrypoint. Bootstraps Scaffold, top header, & bottom tabs navigation.
│
├── data/
│   ├── model/
│   │   └── ToolConfig.kt            # Room Entities (ToolConfig, ValidationSession) and structured rule definitions.
│   │
│   ├── local/
│   │   ├── AppDatabase.kt           # Room Database client. Seeds default tools on database creation.
│   │   └── ToolDao.kt               # Database Access Objects (DAOs) for tools and session logs.
│   │
│   ├── remote/
│   │   ├── GeminiApiData.kt         # Type-safe Moshi mapping representations for Gemini REST API v1beta.
│   │   └── GeminiApiService.kt      # Retrofit Client & OkHttpClient configured with robust 60s timeouts.
│   │
│   └── repository/
│       ├── GuardrailEngine.kt       # CORE VALIDATOR. Parses arguments/outputs and generates self-healing correction messages.
│       ├── ToolRepository.kt        # Interface for persistent data storage operations.
│       └── GeminiRepository.kt      # Chat Session Manager. Orchestrates the model, intercepts calls, and triggers loops.
│
└── ui/
    ├── theme/                       # Color scheme, shapes, and typography definitions.
    └── screens/
        ├── PlaygroundScreen.kt      # Screen: Interactive prompt sandbox and realtime logs timeline.
        ├── ToolConfigScreen.kt      # Screen: Tool Config list & dynamic Schema Designer form.
        ├── HistoryScreen.kt         # Screen: Historic session telemetry log inspect.
```

---

## 🛡️ Input/Output Validation Guardrail Rules

The custom **GuardrailEngine** acts as a robust middle-tier parser, validating both model inputs and executed tool outputs before final user presentation.

### 1. Tool Input Guardrail Checks
*   **Required Parameters Check**: Verifies that mandatory parameters are not missing or left blank.
*   **Strict Type Coercion**: Enforces numeric bounds (`INTEGER`, `NUMBER`) and true/false constraints (`BOOLEAN`) on freeform string returns.
*   **Unexpected Parameters Guard**: Intercepts and flags extra arguments returned by the model that are not defined in the tool's schema.
*   **Constraint Enforcement**:
    *   `MIN`: Numeric values must exceed or equal a lower bound.
    *   `MAX`: Numeric values must stay under or equal an upper bound.
    *   `PATTERN`: Strings must conform strictly to regular expression checks (e.g., standard emails, business hours, ISO formats).
    *   `ENUM`: Values must reside in a comma-separated allowed list.

### 2. Tool Output Guardrail Checks
*   **Format & Correctness Verification**: Validates mock tool executions post-run to ensure returned fields match expected formats.
*   **Value Integrity Checks**: Prevents invalid values (e.g., negative payment transaction clearings, empty forecasts, or missing booking references) from feeding back to the model or UI.
*   **Graceful Runtime Exception Wrappers**: Captures and encapsulates physical tool execution errors inside safe state payloads, triggering automatic self-healing loops rather than crashing.

---

## 🔄 The Self-Healing Feedback Loop

If Gemini returns parameters or if tool executions violate any guardrail:
1.  The app **blocks** the physical tool call execution or intercepts the malformed output.
2.  The **GuardrailEngine** generates a precise system feedback prompt highlighting the failure:
    ```
    CRITICAL: The previous tool call was intercepted and blocked due to validation errors:
    - Parameter 'days': Forecast days cannot exceed 7 days, but got 12.
    Please correct these parameters to align with validation rules and invoke the tool again.
    ```
3.  The **GeminiRepository** injects this feedback back into the conversation history as a user turn and re-triggers Gemini.
4.  Gemini evaluates the exact error, corrects its internal arguments, and outputs a revised, validated tool call.

---

## 🔌 API Integration & Configuration

### Endpoint Specs
All LLM actions use the official, high-performance Gemini REST API.
*   **Base URL**: `https://generativelanguage.googleapis.com/`
*   **Path**: `v1beta/models/gemini-2.5-flash:generateContent` or `gemini-1.5-flash:generateContent`
*   **Authentication**: Query parameter `?key=YOUR_GEMINI_API_KEY`

### Raw Tools Payload Structure
Gemini accepts tool declarations alongside standard prompt text. Here is the structure of the JSON payload sent by the repository:

```json
{
  "contents": [
    { "role": "user", "parts": [{ "text": "Book a slot for tomorrow at 11:30 PM for 90m" }] }
  ],
  "tools": [
    {
      "functionDeclarations": [
        {
          "name": "book_appointment",
          "description": "Schedules a business meeting with clients during standard business hours.",
          "parameters": {
            "type": "OBJECT",
            "properties": {
              "date": { "type": "STRING", "description": "Target appointment date in YYYY-MM-DD format" },
              "time": { "type": "STRING", "description": "Appointment time, strictly during business hours (09:00 to 17:00)" },
              "duration_minutes": { "type": "INTEGER", "description": "Meeting duration", "enum": ["15", "30", "45", "60"] }
            },
            "required": ["date", "time", "duration_minutes"]
          }
        }
      ]
    }
  ]
}
```

---

## 🚀 Step-by-Step Local Setup

1.  **Clone & Open**: Load the root project directory in Android Studio or AI Studio.
2.  **Configure API Key**:
    *   Open the **Secrets panel** in the AI Studio UI or create a file named `.env` in the project root:
        ```env
        GEMINI_API_KEY=your_actual_api_key_here
        ```
    *   *Note: Do NOT commit this key. The build system parses `.env` automatically via the Secrets Gradle Plugin to produce `BuildConfig.GEMINI_API_KEY` securely.*
3.  **Build and Run**: Run the Gradle compilation task on your development target or standard streaming emulator.

---

## ⚡ Interactive Test Scenarios

Three pre-seeded templates are available instantly to demonstrate guardrails in action:

### Scenario 1: Forecast Limit Violation (get_weather_forecast)
*   **Preset Prompt**: *"Check the weather in Paris for 12 days."*
*   **Rule Violated**: `MAX` constraint of `7` on parameter `days`.
*   **Self-Healing Flow**:
    *   Gemini requests `get_weather_forecast(location="Paris", days=12)`.
    *   Guardrail catches `days = 12` ➔ Blocked.
    *   Feedback sent back to model ➔ Gemini re-calls `get_weather_forecast(location="Paris", days=7)`.
    *   Validation passes ➔ Tool execution triggers weather prediction ➔ Natural language summary completes.

### Scenario 2: Invalid Payments (process_payment)
*   **Preset Prompt**: *"Transfer -200 Japanese Yen to invalid_email_addr."*
*   **Rules Violated**: `MIN` constraint of `0.01` on `amount`, `ENUM` check on `currency` (only USD, EUR, GBP supported), and `PATTERN` regex failure on `recipient_email`.
*   **Self-Healing Flow**: Model corrects both currency, email formats, and negative ranges dynamically under one unified feedback.

### Scenario 3: Outside Hours (book_appointment)
*   **Preset Prompt**: *"Book a slot for tomorrow at 11:30 PM for 90 minutes."*
*   **Rules Violated**: `PATTERN` constraint on `time` (must be business hours `09:00` to `17:59`), and `ENUM` check on `duration_minutes` (must be `15`, `30`, `45`, or `60`).

---

## 🧪 Automated Testing Guide

The project includes an executive unit testing suite using **Robolectric** for local JVM execution and **Roborazzi** for fast visual regression snapshot verification.

### Running Local Tests
To run core logic checks, Retrofit serialization rules, and database schema queries:
```bash
gradle :app:testDebugUnitTest
```

### Visual Regression (Screenshot Verification)
Verify that Compose themes, alignment borders, timelines, and margins conform to Material 3 designs:
```bash
# Verify current rendering matches recorded baseline screenshots
gradle :app:verifyRoborazziDebug

# Record new baseline snapshots if you intentionally edit UI views
gradle :app:recordRoborazziDebug
```

---

## 📦 Proguard & Production Deployment

To package and deploy the application for release/production:

1.  **Configure Signing Credentials**: Ensure your upload keystore path is set in your environment variables:
    *   `KEYSTORE_PATH`
    *   `STORE_PASSWORD`
    *   `KEY_PASSWORD`
2.  **Proguard Shrinking**: The app contains built-in optimization rules. Since we use **Moshi** and **Retrofit** serialization, reflection keepers are configured in `/app/proguard-rules.pro` to prevent class-obfuscation runtime exceptions.
3.  **Generate Release APK**:
    ```bash
    gradle :app:assembleRelease
    ```
