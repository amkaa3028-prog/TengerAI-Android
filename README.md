# TengerAI Android · Тэнгэр AI

An experimental Mongolian-language Android study assistant for offline OCR, practice-question review, calculation, and optional AI explanations. It uses Java, local web assets, Tesseract OCR and an optional Python/Ollama backend.

**Status:** early prototype, not a production release. Device testing, accessibility, privacy auditing and real AI integration testing remain open. This is the initial public source snapshot; it does not claim existing users or adoption.

## Features
- Mongolian and English OCR, with local text review.
- Practice-question parsing and answer-key comparison.
- Calculator and optional AI chat.
- Optional HTTPS connection to a local Ollama backend.

## Project layout
- `Source-Code/Android/` — Android Java and web assets.
- `Source-Code/Backend/` — local Python backend.
- `Source-Code/Shared/` — protocol.
- `Tests/` — source tests.
- `Documentation/` — Mongolian documentation, prior test notes and third-party notices.

## Build prerequisites
Android SDK 35, Java 17 and Gradle 8.9. This source-only publication intentionally excludes the original debug APK, backups, screenshots, generated test logs and vendored binaries. Before building, restore these upstream dependencies locally:
- Tesseract4Android 4.8.0 AAR from the official upstream project/JitPack; place it at `Source-Code/Android/app/libs/tess.aar`.
- English and Mongolian OCR models (`eng.traineddata`, `mon.traineddata`) from https://github.com/tesseract-ocr/tessdata_fast; place in `Source-Code/Android/app/src/main/assets/`.
- Use locally installed Gradle 8.9 to run `gradle :app:assembleDebug` in `Source-Code/Android`, or regenerate the Gradle wrapper. The wrapper JAR is not included.

For backend setup, install `Source-Code/Backend/requirements.txt` in a virtual environment and follow the setup guide. The optional AI service may require credentials; never commit credentials to the repository.

Run the JavaScript core tests with `node Tests/core.test.js`. Android compilation and device operation have not been reverified for this public snapshot.

## Монгол хэлээр
[Монгол заавар](Documentation/README-MN.md) · [Тохиргоо](Documentation/Setup-Guide-MN.txt) · [Хөгжүүлэлтийн явц](PROGRESS.md)

Original documentation references private backup and APK files that are intentionally not part of the public source repository.

## License and contributions
Apache 2.0 (see LICENSE). Third-party components retain their respective licenses; see [third-party notes](Documentation/Third-Party.md). Contributions, reproducible bug reports and translation improvements are welcome.
