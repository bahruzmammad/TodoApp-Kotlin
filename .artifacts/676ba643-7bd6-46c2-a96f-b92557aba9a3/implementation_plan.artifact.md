# Implementation Plan - Ktor Backend & Android Monorepo

## Proposed Changes

### Monorepo Structure & Dependencies
- **[MODIFY] [settings.gradle.kts](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/settings.gradle.kts)**: Include `:backend` module.
- **[MODIFY] [libs.versions.toml](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/gradle/libs.versions.toml)**: Add Ktor 3.6.2, Logback 1.6.8, and kotlin-jvm plugin.
- **[NEW] [backend/build.gradle.kts](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/backend/build.gradle.kts)**: Configure JVM Kotlin application module with Ktor Netty, ContentNegotiation, Serialization, and logging.

### Ktor Backend & Frontend Landing Page (Task 1)
- **[NEW] [Application.kt](file:///home/bahruzmammad/AndroidStudioProjects/MyApplication/backend/src/main/kotlin/com/example/backend/Application.kt)**:
  - Implement Ktor server with Netty engine.
  - Setup routing:
    - Root route (`/`): HTML landing page featuring a stunning Tailwind CSS design, feature showcase (Notes, Todos, Profile, Authentication, Adaptive Layouts), and a prominent download CTA button pointing to `/download`.
    - API health endpoint (`/api/health`): Returns JSON status `{ "status": "healthy", "app": "My Application Backend" }`.
    - Download route (`/download`): Serves the built debug APK (`app-debug.apk`) from `app/build/outputs/apk/debug/app-debug.apk` with appropriate headers (`Content-Disposition: attachment; filename="app-debug.apk"`).

### APK Building & Static Routing (Task 2)
- Configure Gradle task or file resolution so that the backend can locate and serve `app/build/outputs/apk/debug/app-debug.apk`. If the APK is not built yet during backend execution, provide a helpful fallback or instruction to run `:app:assembleDebug`.

### Verification (Task 4)
- Run `./gradlew :app:assembleDebug` to build the Android app APK.
- Run `./gradlew :backend:run` or test the backend compilation and endpoints.
