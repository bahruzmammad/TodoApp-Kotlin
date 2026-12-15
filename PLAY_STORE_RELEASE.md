# Google Play Store Release Checklist

1. **Set Your Unique Application ID**
   - In `app/build.gradle.kts`, replace `applicationId = "com.example.myapplication"` with your own reverse-domain package name (e.g. `com.yourdomain.inknote`) before creating the app in Google Play Console.

2. **Create a Release Upload Keystore**
   ```bash
   keytool -genkeypair -v -keystore release-keystore.jks -keyalg RSA -keysize 2048 -validity 10000 -alias inknote
   ```
   Create `keystore.properties` in the repo root (gitignored):
   ```properties
   storeFile=release-keystore.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=inknote
   keyPassword=YOUR_KEY_PASSWORD
   ```

3. **Configure Production Links (`local.properties`)**
   ```properties
   API_BASE_URL=https://your-deployed-backend.example.com
   GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
   PRIVACY_POLICY_URL=https://your-username.github.io/your-repo/privacy.html
   ```

4. **Configure Google Cloud OAuth for Release SHA-1**
   - Register your release keystore's SHA-1 fingerprint (and Play App Signing SHA-1 from Play Console) under an Android OAuth client in Google Cloud Console, and pair it with your Web Client ID (`GOOGLE_WEB_CLIENT_ID`).

5. **Build the Signed App Bundle (`.aab`)**
   ```bash
   ./gradlew :app:bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`

6. **Play Console Store Listing & Data Safety**
   - Store copy is ready in `fastlane/metadata/android/en-US/`.
   - Screenshots are ready in `frontend/assets/screenshots/`.
   - Privacy Policy URL: `https://<your-username>.github.io/<your-repo>/privacy.html`.
   - Data Safety declaration: Notes and tasks are stored locally on device; if the user signs in with Google, email/name and synced notes/tasks are transmitted encrypted in transit (HTTPS).
