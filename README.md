# আকাশ স্মার্ট স্ক্যানার প্রো (Akash Smart Scanner Pro — Android)

Bangladeshi Birth Registration Certificate (জন্ম নিবন্ধন সনদ) & National ID (NID) smart OCR scanner built natively for Android with Kotlin and Jetpack Compose.

## Features

- **Gemini 4 AI Two-Pass OCR (Firebase AI Logic)**: Uses `gemini-4-hydrogen` (with automatic `gemini-3.5-flash-lite` fallback) to extract Bengali and English names, parents' names, dates of birth, and 17-digit BRN / 10-or-13-digit NID numbers—followed by 10x macro-zoom strip verification on cropped ID & DOB regions. No client-side API key required.
- **Offline On-Device OCR**: Works offline via ML Kit Text Recognition (`com.google.mlkit:text-recognition`) with Bengali/English transliteration (`bn2en` / `en2bn`), date normalization, and age calculation.
- **Single & Family Batch Modes**: Scan one document immediately or batch-scan up to 10 images / PDF pages organized by serial member tabs and expandable cards.
- **PDF & Camera Support**: Native Android `PdfRenderer` support for multi-page PDFs, system document/image picker, and `Camera` capture with runtime permission handling.
- **Interactive Crop & Zoom**: Drag-to-select crop overlay to isolate specific ID numbers or document regions and re-scan.
- **17-Digit Verification, Copy & Export**: Real-time grouped digit verification (`XXXX • XX • XXXXX • XXXXXX`), per-field and full-text clipboard copy, line-by-line copy view, `.txt` document export, and local Room scan history.
