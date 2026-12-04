# Release APK Download Folder

This `download/` directory sits outside `app/`, so files here are **never included inside the compiled APK**.

## Release File
- `Texpark-AI-releasable.apk` *(APK only — no `.aab` bundle)*

## Fixing "App not installed or conflicts with existing app"
If an older or debug-signed version of **Texpark AI** is already installed on your phone, Android will reject installing a release-signed APK over it. Uninstall the existing **Texpark AI** app on your phone once, then install `Texpark-AI-releasable.apk`.

## Rebuilding on GitHub Actions
See `github-release/README.md` for pushing `scripts/build-release-apk.sh` and running the **Build Publishable Release** workflow using your `STORE_PASSWORD` and `KEY_PASSWORD` secrets.
