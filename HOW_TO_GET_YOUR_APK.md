# How to Get and Install the BloomQuest APK (Step-by-Step for Phone)

This guide shows you exactly how to get your Android APK file as a `.zip`, extract it on your phone, and install it.

---

## METHOD 1: Download Pre-Built APK Directly from GitHub (Easiest - 100% on Phone)

Whenever you push a commit to your GitHub repository, GitHub Actions automatically builds the Android APK for you and packages it as a downloadable `.zip` file under **Artifacts**.

### Step 1: Open GitHub on Your Phone Browser
1. Open Chrome (or your preferred browser) on your phone.
2. Go to your repository: `https://github.com/mobinis/Self-care-and-life-changing-`
3. Tap on the **Actions** tab (near the top bar below the repository name).
   *(Tip: If you don't see the Actions tab, request "Desktop site" in your browser menu).*

### Step 2: Open the Latest Build
1. In the Actions list, tap on the latest workflow run named **"Build Android APK"** (it will have a green checkmark once finished, usually takes 2–3 minutes).

### Step 3: Download the APK Zip
1. Scroll down to the bottom of the run page to the **Artifacts** section.
2. You will see:
   - **`BloomQuest-Debug-APK`** (or `BloomQuest-Release-APK`)
3. Tap on **`BloomQuest-Debug-APK`**.
4. Your browser will download **`BloomQuest-Debug-APK.zip`** directly to your phone's `Downloads` folder.

### Step 4: Extract the Zip and Install on Your Phone
1. Open your phone's **My Files** or **Files** app.
2. Go to your **Downloads** folder.
3. Tap on **`BloomQuest-Debug-APK.zip`** and tap **Extract**.
4. Inside the extracted folder, tap **`app-debug.apk`**.
5. When prompted, tap **Install** (if prompted "Allow from this source", toggle it to ON).
6. BloomQuest is now installed and ready on your home screen!

---

## METHOD 2: Offline Web Distribution Zip (`bloomquest-dist-web.zip`)

If you want the complete, standalone offline web application packaged as a zip:

- **File in repository**: `bloomquest-dist-web.zip` (in project root).
- **Contents**: Complete compiled production bundle (`index.html`, all JS, CSS, audio assets).
- **How to use**:
  1. Download or extract `bloomquest-dist-web.zip`.
  2. You can open `index.html` directly in any mobile browser offline, or drop the folder into **Website 2 APK Builder**, **PWA Builder**, or **Capacitor** to wrap it into an APK instantly.

---

## What Was Fixed in This Update

1. **Pre-warming / Dev Server Crash Fixed**: Removed redundant `--host 0.0.0.0 --port 3000` from `package.json` `"dev"` script that was causing duplicate arguments and crashing the development server process.
2. **Missing Keystore Fixed**: Generated `debug.keystore` and `debug.keystore.base64` in the project root.
3. **Gradle Build Fail-Safe**: Updated `app/build.gradle.kts` and `.github/workflows/build-apk.yml` with automatic keystore generation and fallback to default Android debug signing so GitHub Actions will build and upload `BloomQuest-Debug-APK` without crashing.
