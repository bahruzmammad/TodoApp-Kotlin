# Implementation Plan - Cloud Sync, Google OAuth, Todo Due Times & Enhanced Web Landing Page

This implementation plan covers the complete set of requirements: Ktor backend cloud sync and Google OAuth endpoints, Todo due time / reminder support in Android app models and UI, Google Sign-In / OAuth integration in Android, cloud synchronization repository, enhanced web landing page with Material 3 design aesthetics, app screenshots, GitHub link, APK download, and monorepo finalization.

## User Review Required

> [!IMPORTANT]
> - **Google OAuth Client ID**: To test Google Sign-In on Android, ensure a valid Web/Android Client ID is configured or mocked appropriately for development testing.
> - **Ktor Backend Port**: The backend runs on port `8080`. Ensure devices/emulators connect via `http://10.0.2.2:8080` (or `http://localhost:8080` for desktop/tests).

## Proposed Changes

### Backend (Ktor)

#### [MODIFY] [Application.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/backend/src/main/kotlin/com/example/backend/Application.kt)
- Implement `/api/auth/google` endpoint for verifying Google ID tokens and returning user sessions/JWT tokens.
- Implement `/api/sync` (POST and GET) endpoints to persist and synchronize user todos and notes across devices.
- Enhance the HTML root landing page (`/`) with Material 3 design styling, app screenshots showcasing Dashboard & Todo Detail, GitHub repository link, direct APK download button (`/download`), and personal productivity mission statement.

---

### Android App (`:app`)

#### [MODIFY] [AppModels.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/data/AppModels.kt)
- Add `dueTimestamp: Long?` and `reminderEnabled: Boolean` to `Todo` data model.
- Add sync metadata (`updatedAt: Long`, `synced: Boolean`) to `Todo` and `Note` models.

#### [MODIFY] [Repository.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/data/Repository.kt)
- Implement cloud synchronization logic with Ktor/HTTP client pointing to backend `/api/sync`.
- Add local database/persistence methods supporting due times and reminder scheduling.

#### [MODIFY] [AuthViewModel.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/ui/auth/AuthViewModel.kt)
- Add Google Sign-In / OAuth authentication handling, communicating with `/api/auth/google`.

#### [MODIFY] [LoginScreen.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/ui/auth/LoginScreen.kt) & [SignUpScreen.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/ui/auth/SignUpScreen.kt)
- Add Google Sign-In button with Material 3 expressive styling.

#### [MODIFY] [TodoDetailScreen.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/ui/todos/TodoDetailScreen.kt) & [DashboardScreen.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/app/src/main/java/com/example/myapplication/ui/dashboard/DashboardScreen.kt)
- Add UI controls for setting todo due time / reminders and displaying sync status badges.

---

### Monorepo & GitHub Finalization

#### [MODIFY] [README.md](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/README.md)
- Create comprehensive documentation detailing backend setup, Android app build instructions, cloud sync API specs, and web landing page deployment.

---

## Verification Plan

### Automated Tests
- Run backend unit tests and Ktor routing tests.
- Run Android unit and instrumentation tests (`./gradlew :app:testDebugUnitTest`, `./gradlew :backend:test`).

### Manual Verification
- Verify Ktor backend server starts and serves the enhanced landing page with screenshots and APK download.
- Verify Google OAuth sign-in flow and cloud synchronization between local app state and backend `/api/sync`.
- Verify Todo due times and reminders are fully functional in the UI.
