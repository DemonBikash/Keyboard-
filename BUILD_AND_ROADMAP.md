# ColourBoard — Build Guide (Gradle & Termux CLI) & Root Testing Notes

## Application Overview
- **App Name:** ColourBoard
- **Application ID / Package Name:** `Com.DemonBikash.colourboard` (Android namespace `com.example`)
- **Target SDK:** Android 14 / 15 / 16+ (API 34–36), Min SDK 24
- **Root Support:** Optional opt-in `su` integration supporting **Magisk**, **KernelSU**, and **APatch** with a first-launch **"Are you using Root or No Root?"** onboarding screen and full crash-free non-root fallback.
- **Analysis-First Prediction Gate:** Local `TypingPatternAnalyzer` withholds word suggestions for a persistent user-selected **1-hour or 5-hour** window (`SharedPreferences` start timestamp) while learning local word/prefix/bigram frequencies, then unlocks Samsung-style blur-and-squeeze predictions automatically.

---

## Building with Standard Gradle
```bash
gradle :app:assembleDebug
```
The signed debug APK is output under `app/build/outputs/apk/debug/`.

---

## Building with Termux CLI Toolchain (`aapt2`, `kotlinc`, `d8`, `apksigner`)
1. **Compile Android Resources with `aapt2`:**
   ```bash
   aapt2 compile --dir app/src/main/res -o build/res.zip
   aapt2 link \
     -I "$ANDROID_JAR" \
     --manifest app/src/main/AndroidManifest.xml \
     --rename-manifest-package Com.DemonBikash.colourboard \
     -o build/unsigned.apk \
     --java build/gen \
     build/res.zip
   ```
2. **Compile Kotlin Sources (`kotlinc` + Compose compiler plugin + ML Kit OCR classes):**
   ```bash
   kotlinc \
     -classpath "$ANDROID_JAR:$COMPOSE_AND_ANDROIDX_JARS:$MLKIT_TEXT_RECOGNITION_JARS" \
     -Xplugin="$COMPOSE_COMPILER_PLUGIN_JAR" \
     -d build/classes \
     build/gen/com/example/R.java \
     $(find app/src/main/java -name "*.kt")
   ```
3. **Dex Bytecode with `d8`:**
   ```bash
   d8 --min-api 24 --lib "$ANDROID_JAR" --output build/dex build/classes/**/*.class $RUNTIME_JARS
   ```
4. **Package, Zipalign & Sign with `apksigner`:**
   ```bash
   zip -j build/unsigned.apk build/dex/classes*.dex
   zipalign -f 4 build/unsigned.apk build/aligned.apk
   apksigner sign --ks debug.keystore --ks-pass pass:android --out build/colourboard-debug.apk build/aligned.apk
   ```

---

## Testing on a Rooted Android Device (Magisk / KernelSU / APatch)
1. **Install the APK** on your rooted device (`adb install -r colourboard-debug.apk` or tap install on-device).
2. **First Opening Screen ("Are you using Root or No Root?"):**
   - Tap **Use Root (Request su)** to trigger your root manager's superuser grant dialog (**Magisk**, **KernelSU**, or **APatch**).
   - Verify the provider badge appears (`Magisk`, `KernelSU`, or `APatch`) and transitions smoothly into the 4-step ColorOS 17 setup flow.
   - If you deny `su` or test on a non-rooted phone, verify the clear status banner lets you tap **Retry** or **Continue No Root** cleanly with zero crashes.
3. **Root-Assisted IME Switch:**
   - In **Setup & Test**, tap **Root Auto-Enable & Switch IME** to run `su -c "ime enable ... && ime set ..."` and verify ColourBoard activates immediately.
4. **One-Tap Root Screen OCR (`screencap` + On-Device ML Kit OCR):**
   - Open any app with visible text and bring up ColourBoard.
   - **Tap** the violet **OCR** pill in the keyboard toolbar to capture the screen via `su screencap`, extract text on-device, and pop up the Smart Copy Quick-Paste chip.
   - **Long-press** the **OCR** pill to capture, extract, and auto-paste text straight into the active input field.
5. **Non-Root Fallback Verification:**
   - In **Themes & Feel → Root (su) Extension Mode**, switch Root OFF (or tap **Change Root / No Root**).
   - Verify the toolbar OCR pill hides cleanly, standard Android Input Settings/Picker cards work normally, and **Photo OCR** in the Playground runs zero-permission on-device OCR via Android Photo Picker.
