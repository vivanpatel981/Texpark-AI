# GitHub Release APK Setup Guide

Because AI Studio's GitHub sync skips `.github/workflows/` files, the build logic lives in `scripts/build-release-apk.sh` (which pushes cleanly to GitHub), and the short workflow template is kept right here in `github-release/release-apk-workflow.yml`.

## Step 1: Push Project to GitHub
Push from AI Studio to your GitHub repository as usual (`scripts/` and `github-release/` will sync automatically).

## Step 2: Add GitHub Secrets
In your GitHub repository, go to **Settings -> Secrets and variables -> Actions -> New repository secret** and add:
- `STORE_PASSWORD`: your keystore password
- `KEY_PASSWORD`: your upload key password
- `UPLOAD_KEYSTORE_BASE64` *(optional, add after your first run)*: Base64 of `my-upload-key.jks` so every future release keeps the exact same signature

## Step 3: Enable the Workflow on GitHub
1. Open your repository on GitHub -> **Add file -> Create new file**.
2. Enter filename: `.github/workflows/release.yml`
3. Copy the contents of `github-release/release-apk-workflow.yml` and paste it there, then click **Commit changes**.
4. Open **Actions -> Build Publishable Release -> Run workflow**.

## Step 4: Download & Install on Android
1. From the completed workflow run, download **`Texpark-AI-download`** (`Texpark-AI-releasable.apk` only; no `.aab`).
2. **Important (Fix "App not installed or conflicts with existing app"):** If you previously installed a debug or older version of **Texpark AI** on your phone, uninstall that old app once before installing `Texpark-AI-releasable.apk`.
3. Also download **`upload-keystore-backup`** (`my-upload-key.jks`) from your first run and store its Base64 in `UPLOAD_KEYSTORE_BASE64` (`base64 -w 0 my-upload-key.jks`) so future release APKs update in place without uninstalling.
