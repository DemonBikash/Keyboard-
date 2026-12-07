# ColourBoard

A modern Android 14/15/16+ keyboard (`Com.DemonBikash.colourboard`) combining Gboard ergonomics with ColorOS 17 glass styling, glide/swipe typing, analysis-first predictions, per-category sound & haptic studio, unlimited clipboard with search & pin protection, and optional Root (`su`) extensions with full No Root fallback.

## Highlights

- **Root / No Root Opening Choice**: Opt-in `su` detection (Magisk / KernelSU / APatch) for one-tap `screencap` OCR and root-assisted IME switching, with seamless No Root fallback.
- **4-Step ColorOS 17 Boot Sequence**: Smooth animated greeting, brand reveal, prism gradient tagline, and constellation ready screen.
- **Gboard Ergonomics + Swipe Typing**: Continuous glide/swipe typing with glowing prism trail & live word preview, sliding spacebar cursor control, and Backspace left-swipe word highlighting & deletion.
- **Analysis-First Suggestion Bar**: Configurable 1-hour or 5-hour typing analysis window before Samsung-style blur/squeeze predictions unlock.
- **Sound & Haptic Studio**: Built-in presets plus custom audio files safely copied into internal storage for 5 key categories.
- **Unlimited Clipboard & OCR**: Search, quick-filter chips, Pin protection, Clear Unpinned, auto-clear timers, plus tap and long-press Screen/Photo OCR block selection.

## Automatic GitHub APK Builds

Every push to `main` (or manual trigger under the **Actions** tab) runs `.github/workflows/build-colourboard-apk.yml`, executes the unit tests, and uploads `ColourBoard-debug-apk` under the workflow run's **Artifacts** section.
