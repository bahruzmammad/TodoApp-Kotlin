# InkNote — Monorepo (Android App, Ktor Backend, GitHub Pages Frontend)

**InkNote** is a local-first Markdown Notes & Tasks productivity app for Android, paired with an optional Ktor sync backend and a static GitHub Pages landing site.

## Monorepo Structure

```text
.
├── app/                         # Android app (Kotlin, Jetpack Compose, Material 3, Navigation 3)
├── backend/                     # Ktor Netty API server (Google ID token verify + PBKDF2 + sync)
├── frontend/                    # GitHub Pages static site (HTML, CSS, JS, SEO, Privacy Policy)
├── fastlane/metadata/android/   # Google Play Store listing text & changelog
├── .github/workflows/pages.yml  # GitHub Actions workflow for GitHub Pages
├── .env.example                 # Monorepo environment & link configuration guide
└── PLAY_STORE_RELEASE.md        # Step-by-step Play Store release guide
```

## Screenshots

| Home (Light) | Home (Dark) | Note Editor | Task Editor | Profile & Sync |
| :---: | :---: | :---: | :---: | :---: |
| ![Home Light](frontend/assets/screenshots/home-light.png) | ![Home Dark](frontend/assets/screenshots/home-dark.png) | ![Note Editor](frontend/assets/screenshots/note-editor.png) | ![Task Editor](frontend/assets/screenshots/task-editor.png) | ![Profile](frontend/assets/screenshots/profile.png) |

---

## 1. Environment & Links Setup

See [`.env.example`](.env.example), [`app/.env.example`](app/.env.example), [`backend/.env.example`](backend/.env.example), and [`frontend/config.example.js`](frontend/config.example.js).

### Android App (`local.properties` in repo root)
```properties
API_BASE_URL=https://your-backend-domain.example.com
GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
PRIVACY_POLICY_URL=https://your-username.github.io/your-repo/privacy.html
```
> For local Android emulator debug builds, `http://10.0.2.2:8080` is permitted only in `app/src/debug/res/xml/network_security_config.xml`. Release builds strictly enforce HTTPS.

### Backend (`backend/.env` or hosting provider env vars)
```env
HOST=0.0.0.0
PORT=8080
GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
ALLOWED_ORIGINS=https://your-username.github.io
```

### Frontend (`frontend/config.js`)
Update `BACKEND_URL`, `PLAY_STORE_URL`, `GITHUB_REPO_URL`, and `SITE_URL` in [`frontend/config.js`](frontend/config.js), and update canonical links in [`frontend/robots.txt`](frontend/robots.txt) and [`frontend/sitemap.xml`](frontend/sitemap.xml).

---

## 2. Running & Building

### Android App
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:bundleRelease   # For Google Play Store
```

### Backend Server
```bash
./gradlew :backend:run
# Or via Docker:
docker build -f backend/Dockerfile -t inknote-backend .
docker run -p 8080:8080 --env-file backend/.env inknote-backend
```

### Frontend (GitHub Pages)
Push to `main` and enable **Settings → Pages → Source: GitHub Actions**. The workflow in [`.github/workflows/pages.yml`](.github/workflows/pages.yml) deploys `./frontend`.
To preview locally:
```bash
python3 -m http.server 8000 --directory frontend
```
