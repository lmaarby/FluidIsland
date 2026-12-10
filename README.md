# FluidIsland — Samsung Galaxy A54 5G (One UI 8.5 / One UI 9 Edition)

Native Kotlin + Jetpack Compose Dynamic Island (iOS) & Fluid Cloud (ColorOS) hybrid rebuilt specifically for **Android 16 (One UI 8.5, API 36)** and **Android 17 (One UI 9.0, API 37)** on the **Samsung Galaxy A54 5G**.

## Key One UI 8.5 / One UI 9 & Galaxy A54 Optimizations
- **Built for Android 17 (API 37) & Android 16 (API 36):** AGP 9.4.1 (built-in Kotlin), Gradle 9.6.0, Compose BOM 2026.08.00, mandatory edge-to-edge (`enableEdgeToEdge`), predictive back (`BackHandler` + `enableOnBackInvokedCallback`), and Android 17 RAM-safe bitmap downsampling (`BitmapScaler.kt`).
- **Galaxy A54 5G Cutout Calibration:** Pre-tuned for the 6.4" 120Hz Infinity-O Super AMOLED display (1080x2340 / 412x892 dp, centered punch-hole) + live **Auto-Detect Cutout** button reading `WindowMetrics.windowInsets.displayCutout` so it adapts even if you change One UI Screen Zoom.
- **Android 16/17 Live Updates Capture:** Reads `FLAG_PROMOTED_ONGOING`, `Notification.ProgressStyle` (including multi-color segments), `Notification.MetricStyle`, and `android.shortCriticalText` so third-party delivery, rideshare, and sports apps (Zomato, Swiggy, Uber, Maps) appear natively in the Island even when One UI omits their status bar chip.
- **One UI Lock Screen & Now Bar Coexistence:** Optional *Hide on Lock Screen* toggle prevents overlap with One UI 8.5/9's Stretch Clock and Now Bar.
- **Samsung Background Rebind Guard:** Automatically calls `requestRebind()` if One UI disconnects the notification listener.

## Building the `.apk`

### Option A: Zero-Install Cloud Build (GitHub Actions)
1. Extract the ZIP and push the `FluidIsland` folder contents to a GitHub repository (keeping `.github/workflows/build-apk.yml`).
2. Open the **Actions** tab -> **Build FluidIsland One UI 8.5-9 APK** -> **Run workflow**.
3. Download **FluidIsland-GalaxyA54-OneUI9-apk** from Artifacts and install `app-debug.apk`.

### Option B: Android Studio
1. Open the `FluidIsland` folder in Android Studio (2025/2026 release supporting AGP 9.4 / API 37).
2. Wait for Gradle Sync and build via **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.

## Installing & Enabling on Galaxy A54 (One UI 8.5 / 9)
1. **Temporarily pause Auto Blocker:** Go to *Settings -> Security and privacy -> Auto Blocker* and toggle it off (One UI 8.5/9 lets it auto re-enable after 30 minutes). Install `app-debug.apk`.
2. **Unlock Restricted Settings:** Open FluidIsland and tap **Open App Info -> Allow Restricted Settings** (tap the **⋮** menu in the top-right corner of App Info -> *Allow restricted settings*).
3. **Grant Permissions:** Enable **FluidIsland Overlay** in Accessibility (*Installed apps*) and **FluidIsland Live Alerts** in Notification access.
   - *Note for One UI 9 (Android 17):* If you turned on Google's **Advanced Protection Mode**, Android disables third-party Accessibility Services; disable Advanced Protection if the Accessibility switch remains blocked.
4. **Prevent Deep Sleep:** Tap Grant on **Unrestricted Battery**, and optionally add FluidIsland to *Settings -> Battery -> Background usage limits -> Never auto sleeping apps*.

### Option C: Google Cloud Build (`cloudbuild.yaml`)
1. Enable the **Cloud Build API** in your Google Cloud project and create a Cloud Storage bucket (or use your default Cloud Build bucket).
2. Grant the Cloud Build service account (`<PROJECT_NUMBER>@cloudbuild.gserviceaccount.com` or your trigger's service account) **Storage Object Admin** on the target bucket.
3. Run a one-shot build from the `FluidIsland` directory (no GitHub repo required):
   ```bash
   gcloud builds submit --config=cloudbuild.yaml --substitutions=_ARTIFACT_BUCKET=YOUR_BUCKET_NAME .
   ```
4. Download `app-debug.apk` from `gs://YOUR_BUCKET_NAME/fluidisland/<BUILD_ID>/app-debug.apk` (or connect a GitHub repository in **Cloud Build -> Triggers** to build automatically on every push).
