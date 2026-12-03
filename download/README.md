# Publishable Release Download Folder

This `download/` directory sits outside `app/`, so files placed here are **never included inside the compiled APK or AAB**.

## Expected Release Files
- `Texpark-AI-releasable.apk`
- `Texpark-AI-releasable.aab`

## How to Generate via GitHub Actions
1. Push this repository to GitHub.
2. Open **Settings -> Secrets and variables -> Actions** on your GitHub repository and add:
   - `STORE_PASSWORD`: your keystore password
   - `KEY_PASSWORD`: your upload key password
   - `UPLOAD_KEYSTORE_BASE64` *(optional)*: Base64-encoded `my-upload-key.jks` if you already backed up one from a prior run
3. Go to **Actions -> Build Publishable Release -> Run workflow** (or push a `v*` tag such as `v1.0`).
4. Download the **`Texpark-AI-download`** artifact — it extracts directly into `download/Texpark-AI-releasable.apk` and `download/Texpark-AI-releasable.aab`.
5. If this was your first run without `UPLOAD_KEYSTORE_BASE64`, also download the **`upload-keystore-backup`** artifact (`my-upload-key.jks`) and keep it safe for future Google Play updates (or save its Base64 as `UPLOAD_KEYSTORE_BASE64`).
6. Before publishing to Google Play Console, add the release/Play App Signing SHA-1 fingerprint (printed in the workflow log) to Firebase project `gen-lang-client-0766873680`.
