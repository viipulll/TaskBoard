# TaskBoard — Real-Time Collaborative Task Management Android App

TaskBoard is a native Android application built with **Kotlin**, **XML / ViewBinding**, **Material 3**, **MVVM**, **Firebase Authentication**, and **Cloud Firestore**. Each authenticated user receives an isolated, real-time personal workspace with instant synchronization across Dashboard KPIs, Kanban Board columns, Task Details, Activity History, and User Profile.

---

## Key Features

- **Firebase Authentication (`Email/Password`)**:
  - Account registration with validation, duplicate-submit guard, and automatic `users/{userId}` Firestore profile creation.
  - Sign-in, password reset email support, persistent authenticated session (`SplashActivity` auto-routes logged-in users to `MainActivity`), and clean sign-out that removes Firestore listeners and clears in-memory state.
- **Real-Time Cloud Firestore Sync**:
  - Live `addSnapshotListener` pipelines exposed via Kotlin `StateFlow` / `callbackFlow`.
  - Zero mock data in the application; handles Loading, Empty, Error, and Retry states cleanly.
- **Personal User Dashboards & Kanban Board**:
  - Dynamic greeting from the authenticated user's profile and real-time counts (**Total Tasks**, **To Do**, **In Progress**, **Completed**) plus completion progress bar.
  - 3-column Kanban board (**To Do**, **In Progress**, **Done**) with live column counts, real-time search filtering, quick status switching, and per-column task creation.
- **Complete Task CRUD**:
  - Create tasks (`CreateTaskBottomSheet`) with title, description, due date picker, status, and priority (`Low`, `Medium`, `High`).
  - View, edit, and delete tasks (`TaskDetailActivity`) with confirmation dialog and real-time document observation.
- **Genuine Activity History & Profile**:
  - Real-time activity feed (`users/{userId}/activities/{activityId}`) logging task creation, updates, status moves, and deletions.
  - User profile displaying real `fullName`, `email`, computed initials, missing-profile repair/retry, and sign-out.
- **Owner-Isolated Firestore Security Rules**:
  - Enforces `request.auth.uid == userId`, validates task/user fields, and prevents ownership tampering.

---

## Tech Stack & Dependencies

| Layer | Technology |
|---|---|
| Language | Kotlin (`1.9.24`, JVM 11) |
| UI | Android XML Layouts, Material Components (`1.12.0`), ViewBinding |
| Architecture | MVVM + Repository Pattern (`StateFlow`, `lifecycleScope`, `repeatOnLifecycle`) |
| Async | Kotlin Coroutines & `kotlinx-coroutines-play-services` (`1.7.3`) |
| Backend | Firebase BoM (`33.7.0`), Firebase Authentication, Cloud Firestore |
| Build | Gradle Kotlin DSL, AGP `8.5.0`, Google Services plugin `4.4.2` |
| Target SDK | `minSdk = 24`, `targetSdk = 34`, `compileSdk = 34` |
| Package / App ID | `com.vipul.taskboard` |

---

## Project Structure

```text
app/src/main/java/com/vipul/taskboard/
├── data/
│   ├── firebase/
│   │   └── FirebaseProvider.kt          # FirebaseAuth, Firestore refs & exception mapping
│   ├── model/
│   │   ├── ActivityItem.kt              # users/{uid}/activities/{activityId} model
│   │   ├── Task.kt                      # users/{uid}/tasks/{taskId}, TaskStatus, TaskPriority
│   │   ├── UiState.kt                   # UiState, OperationState, DashboardStats
│   │   └── User.kt                      # users/{uid} profile model
│   └── repository/
│       ├── AuthRepository.kt            # Firebase Auth + profile creation/repair + logout
│       └── TaskRepository.kt            # Real-time Firestore snapshot listeners & CRUD
├── ui/
│   ├── MainActivity.kt                  # Auth guard + bottom navigation host
│   ├── auth/
│   │   ├── SplashActivity.kt            # Persistent session check
│   │   ├── LoginActivity.kt             # Email/password login + password reset
│   │   └── RegisterActivity.kt          # User registration + Firestore profile setup
│   ├── dashboard/
│   │   ├── DashboardFragment.kt         # KPI stats, progress bar & recent tasks
│   │   └── TaskAdapter.kt
│   ├── board/
│   │   ├── BoardFragment.kt             # 3-column Kanban board + live search + quick move
│   │   └── KanbanAdapter.kt
│   ├── activity/
│   │   ├── ActivityFragment.kt          # Real-time personal activity feed
│   │   └── ActivityAdapter.kt
│   ├── profile/
│   │   └── ProfileFragment.kt           # Authenticated profile + sign-out
│   └── task/
│       ├── CreateTaskBottomSheet.kt     # Task creation modal with date picker
│       ├── TaskDetailActivity.kt        # Task details, editing & delete confirmation
│       └── TaskUiHelper.kt              # Shared status/priority toggle & DatePicker helpers
└── viewmodel/
    ├── AuthViewModel.kt
    ├── TaskBoardViewModel.kt
    └── TaskDetailViewModel.kt
```

---

## Firestore Database Architecture

```text
users/{userId}
  ├── uid: String
  ├── fullName: String
  ├── email: String
  ├── createdAt: Timestamp (server)
  ├── updatedAt: Timestamp (server)
  │
  ├── tasks/{taskId}
  │     ├── taskId: String
  │     ├── userId: String
  │     ├── title: String
  │     ├── description: String
  │     ├── status: "To Do" | "In Progress" | "Done"
  │     ├── priority: "Low" | "Medium" | "High"
  │     ├── dueDate: String
  │     ├── createdAt: Timestamp (server)
  │     └── updatedAt: Timestamp (server)
  │
  └── activities/{activityId}
        ├── activityId: String
        ├── userId: String
        ├── userName: String
        ├── userInitials: String
        ├── action: String
        ├── target: String
        └── createdAt: Timestamp (server)
```

Security rules are defined in [firestore.rules](firestore.rules).

---

## Setup & Build Instructions

1. Open the project in Android Studio (or run via Gradle wrapper).
2. Ensure `app/google-services.json` is present locally (see `app/google-services.json.example`; excluded from Git via `.gitignore` for security) and matches package `com.vipul.taskboard` (Firebase project `taskboard-256ad`).
3. In Firebase Console (`taskboard-256ad`):
   - Enable **Authentication -> Sign-in method -> Email/Password**.
   - Create **Cloud Firestore Database** and publish the rules from `firestore.rules`.
4. Build and run unit tests:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```

---

## Prompt for Claude (Generate Final Project Report)

Copy and paste the prompt below into Claude along with this `README.md` (and `firestore.rules` if desired) to generate a complete capstone/final project report:

```text
You are a senior technical writer and Android software architect. Using the project details below for the Android application "TaskBoard", write a comprehensive, well-structured Final Project Report suitable for a university capstone / engineering submission.

### Project Overview
- Application Name: TaskBoard (Real-Time Collaborative Task Board)
- Package Name / Application ID: com.vipul.taskboard
- Platform & Language: Native Android, Kotlin (JVM 11), XML Layouts, Material 3, ViewBinding (no Jetpack Compose)
- Architecture: MVVM (Activities/Fragments -> ViewModels -> Repositories -> FirebaseProvider -> Firebase Auth & Cloud Firestore) using Kotlin Coroutines, StateFlow, callbackFlow, and lifecycle-aware repeatOnLifecycle collection.
- Target SDKs: minSdk 24, targetSdk 34, compileSdk 34, AGP 8.5.0, Kotlin 1.9.24, Gradle Kotlin DSL.
- Brand Identity: Custom adaptive Material 3 app icon and in-app vector brand logo (3-column Kanban board in indigo/emerald palette with completion badge).

### Dependencies & Configuration
- Google Services Gradle plugin: com.google.gms.google-services (4.4.2)
- Firebase BoM: com.google.firebase:firebase-bom:33.7.0
- Libraries: firebase-auth, firebase-firestore, kotlinx-coroutines-play-services:1.7.3, lifecycle-viewmodel-ktx, lifecycle-runtime-ktx, fragment-ktx, activity-ktx
- Configuration: app/google-services.json (Firebase project: taskboard-256ad)

### Implemented Modules & Screens
1. SplashActivity: Checks FirebaseAuth persistent session on launch; routes authenticated users directly to MainActivity, unauthenticated users to LoginActivity.
2. LoginActivity & AuthViewModel: Email/password validation, Firebase sign-in, password reset email, loading indicator, duplicate-submission prevention, and error mapping.
3. RegisterActivity & AuthViewModel: Full name, email, password (>= 6 chars), terms check, Firebase account creation, displayName update, and Firestore user profile document creation at users/{uid}.
4. MainActivity: Enforces authentication guard on create/start, initializes real-time Firestore listeners for the signed-in user UID, and hosts 4 bottom-navigation tabs (Home, Board, Activity, Profile).
5. DashboardFragment & TaskAdapter: Displays personalized greeting, real-time task KPIs (Total Tasks, To Do, In Progress, Completed), completion percentage progress bar, recent tasks list, and Loading/Empty/Error+Retry states.
6. BoardFragment & KanbanAdapter: Displays real-time 3-column Kanban board (To Do, In Progress, Done) with live column counts, search filtering (by title, description, priority, or task key), per-column "+ Add" triggers, and instant status moves via popup menu.
7. CreateTaskBottomSheet: Modal bottom sheet to create tasks in users/{uid}/tasks/{taskId} with Due Date picker, Status selector, Priority selector, loading state, and inline error feedback.
8. TaskDetailActivity & TaskDetailViewModel: Real-time single-task observer at users/{uid}/tasks/{taskId}, editing all fields (updating updatedAt server timestamp), and delete confirmation dialog.
9. ActivityFragment & ActivityAdapter: Real-time activity stream from users/{uid}/activities/{activityId} recording task creations, updates, status moves, and deletions, with empty and error/retry states.
10. ProfileFragment: Displays authenticated user's fullName, email, computed initials, missing-profile recovery/retry, and actual Firebase sign-out that detaches all SnapshotListeners, wipes in-memory StateFlows, and clears the Activity back stack.

### Firestore Database Schema
- users/{userId}: uid, fullName, email, createdAt, updatedAt
- users/{userId}/tasks/{taskId}: taskId, userId, title, description, status ("To Do" | "In Progress" | "Done"), priority ("Low" | "Medium" | "High"), dueDate, createdAt, updatedAt
- users/{userId}/activities/{activityId}: activityId, userId, userName, userInitials, action, target, createdAt

### Security Rules Highlights (firestore.rules)
- Default deny on all unmatched paths.
- Strict owner-only access via request.auth != null && request.auth.uid == userId.
- Field validation on create/update (non-empty title, valid status/priority enums, immutable uid/userId/taskId to prevent privilege escalation or cross-account access).
- Per-user data isolation verified across accounts (User A and User B cannot read or modify each other's subcollections).

### Verification Summary
- Removed all mock data (deleted SampleData.kt and hardcoded sample UI text/counters).
- Full debug APK build (`./gradlew assembleDebug testDebugUnitTest`) passed cleanly with Google Services processing.
- Unit tests (`TaskBoardModelsTest` — 6 tests; `ExampleUnitTest` — 1 test) passed with 0 failures.
- Emulator verification (`Pixel_10`): APK installed and launched cleanly; FirebaseApp initialized; Firebase Authentication user creation succeeded live. (Note: Firestore Cloud API must be enabled and firestore.rules published in Firebase Console for task persistence and multi-user testing.)

### Report Sections to Include
Please organize the Final Project Report with:
1. Executive Summary & Problem Statement
2. System Objectives & Scope
3. System Architecture (MVVM, Data Flow, Real-Time Listener Lifecycle Diagram in text/Mermaid)
4. Technology Stack & Justification
5. UI/UX & Branding Design (Screens, Navigation Flow, Custom Logo)
6. Database Design (Cloud Firestore Collection/Subcollection Schema)
7. Security & Access Control (Authentication Flow & Firestore Security Rules Analysis)
8. Implementation Details (Key Classes, Error Handling, Multi-User Isolation)
9. Testing & Verification Results (Unit Tests, Build Verification, Emulator Runtime Checks, Multi-User Acceptance Test Plan)
10. Challenges Faced, Limitations, and Future Enhancements
11. Conclusion
```
