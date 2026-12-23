# RIDER AI Desk

**RIDER AI Productivity Desk** is a native Android productivity workspace built with Kotlin, Jetpack Compose and Material 3.

## Project identity

- App name: RIDER AI Desk
- Project ID: RIDER-AID-20261221-001
- Application ID: `com.rider.aidesk`
- Developer brand: RIDER
- Minimum Android: Android 7.0 (API 24)
- Compile / target SDK: 36

## Workspaces

- **AI Chat:** on-device chat, persistent chat sessions, history, copy, saved assistant replies, and saved-work context insertion.
- **Document AI:** import PDF/TXT, extract selectable PDF text with page markers, search extracted text, summarize and ask questions with page citations, run on-device image OCR (Latin and Devanagari), extract document tasks, and copy or save results.
- **Writing Studio:** draft emails and messages, choose English/Hindi/Marathi or follow the input language, improve text, check grammar and shorten text; copy and save drafts.
- **Voice Notes:** choose system/English/Hindi/Marathi speech input, use the installed Android speech-recognition service for live speech and supported imported audio, edit transcripts, organize or summarize them with local AI, extract tasks, copy and save notes. Imported-audio transcription requires Android 12+ and a speech service that supports audio URI input; offline availability depends on the service and installed language packs.
- **Translator:** English, Hindi and Marathi translation workflows with copy and save.
- **Local AI Models:** device RAM/storage guidance and model-size recommendations, private multi-model library, .litertlm import or direct HTTPS download with optional SHA-256 verification, active-model switching, inactive-model deletion, free-storage safeguards and runtime initialization with GPU acceleration where supported and automatic CPU fallback.
- **Task Extractor:** extract actionable checklist items from pasted text using the local AI model; owners, due dates and priority are included only when supported by the source.
- **Saved Items:** open, copy and delete saved chat replies, imported document text, document results, drafts, voice notes, translations and extracted tasks.

## Local AI and privacy

- AI text generation uses the LiteRT-LM Android runtime and a compatible model file imported or downloaded by the user.
- Models are not bundled in the APK; users can import compatible `.litertlm` files or optionally download from a direct HTTPS link. An optional SHA-256 check verifies downloaded file integrity. Multiple models can be stored privately and switched from the model manager.
- There is no required account, API key or app backend. Internet access is used only when the user explicitly starts a direct HTTPS model download; everyday AI processing, model storage, chat history and saved work remain on-device.
- Internet permission is present only to support model downloads that the user explicitly starts; ordinary AI processing does not make network requests. Speech recognition is delegated to the installed Android speech service; whether transcription itself works offline depends on that service and its installed language packs.
- Chat history and saved work are stored in the app's local Room database.
- Device RAM and storage checks are estimates. Actual model compatibility is confirmed only when the runtime initializes the selected model.
- Low-memory checks provide a safe retry path; GPU initialization falls back to CPU when needed, and a model that exceeds available memory may still fail to initialize or generate.
- Document import supports selectable-text PDFs and TXT files. Image OCR is available for separately selected image files using bundled on-device Latin and Devanagari text-recognition models; scanned PDF pages can be exported or selected as images for OCR.
- Document Q&A selects relevant extracted passages to fit the model context; answers may need verification. Page references are included only when present in extracted PDF text.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 36, then build the app module. GitHub Actions is manual-only during feature development. After all planned features and code review are complete, start the workflow from the Actions tab; it runs JVM unit tests, builds the debug APK, and launches an API 35 Android emulator for workspace navigation, saved-item Room CRUD, empty-input task validation and local-model selection guard tests with `gradle connectedDebugAndroidTest`.

## Validation status

Feature implementation and code review are separate from build and emulator validation. Do not treat the app as build-verified or testing-ready until the Android build and planned emulator checks have actually completed.
