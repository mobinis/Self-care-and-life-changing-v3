import hashlib
import os
import shutil
import zipfile


def sync_native_web_assets(dist_dir, native_web_dir):
    print(f"Syncing fresh dist/ -> {native_web_dir} (zero archive bloat)...")
    if os.path.isdir(native_web_dir):
        shutil.rmtree(native_web_dir)
    os.makedirs(native_web_dir, exist_ok=True)

    exclude_dirs = {"downloads", "aistudio"}
    for root, dirs, files in os.walk(dist_dir):
        dirs[:] = [d for d in dirs if d not in exclude_dirs]
        rel_dir = os.path.relpath(root, dist_dir)
        dest_dir = native_web_dir if rel_dir == "." else os.path.join(native_web_dir, rel_dir)
        os.makedirs(dest_dir, exist_ok=True)
        for f in files:
            if f.endswith(".zip") or f.endswith(".apk") or f.endswith(".sha256"):
                continue
            shutil.copy2(os.path.join(root, f), os.path.join(dest_dir, f))


def create_web_dist_zip(output_zip_path, dist_dir):
    print(f"Creating Cairn Offline Web/PWA ZIP: {output_zip_path}...")
    with zipfile.ZipFile(output_zip_path, "w", compression=zipfile.ZIP_DEFLATED) as z:
        for root, dirs, files in os.walk(dist_dir):
            dirs[:] = [d for d in dirs if d not in ["downloads", "aistudio"]]
            for f in files:
                if f.endswith(".zip") or f.endswith(".apk") or f.endswith(".sha256"):
                    continue
                full_p = os.path.join(root, f)
                rel_p = os.path.relpath(full_p, dist_dir)
                z.write(full_p, rel_p)
    size_mb = os.path.getsize(output_zip_path) / (1024 * 1024)
    print(f"Offline Web ZIP created: {output_zip_path} ({size_mb:.2f} MB)")


def create_complete_release_zip(output_zip_path, base_dir):
    print(f"Creating Cairn Complete Release ZIP: {output_zip_path}...")
    include_dirs = ["dist", "src", "public", "app", "native", "docs", "tests", "scripts", "gradle", ".github"]
    include_files = [
        "package.json",
        "package-lock.json",
        "index.html",
        "server.js",
        "vite.config.ts",
        "tsconfig.json",
        "metadata.json",
        "README.md",
        "BETA_PROGRESS.md",
        "BETA_DECISIONS.md",
        "build.gradle.kts",
        "settings.gradle.kts",
        "gradle.properties",
        "gradlew",
        "gradlew.bat",
        "firebase-applet-config.json",
    ]
    exclude_dirs = {".gradle", "build", ".idea", "downloads", "node_modules", ".git", ".playwright-cli", "aistudio"}

    with zipfile.ZipFile(output_zip_path, "w", compression=zipfile.ZIP_DEFLATED) as z:
        for fname in include_files:
            fpath = os.path.join(base_dir, fname)
            if os.path.isfile(fpath):
                z.write(fpath, fname)

        for dname in include_dirs:
            dpath = os.path.join(base_dir, dname)
            if not os.path.isdir(dpath):
                continue
            for root, dirs, files in os.walk(dpath):
                dirs[:] = [d for d in dirs if d not in exclude_dirs]
                for f in files:
                    if f.endswith(".zip") or f.endswith(".apk") or f.endswith(".sha256"):
                        continue
                    full_p = os.path.join(root, f)
                    rel_p = os.path.relpath(full_p, base_dir)
                    z.write(full_p, rel_p)

    size_mb = os.path.getsize(output_zip_path) / (1024 * 1024)
    print(f"Complete Release ZIP created: {output_zip_path} ({size_mb:.2f} MB)")


def compute_sha256(file_path):
    h = hashlib.sha256()
    with open(file_path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()


def main():
    base_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
    dist_dir = os.path.join(base_dir, "dist")
    downloads_dir = os.path.join(base_dir, "public", "downloads")
    native_web_dir = os.path.join(base_dir, "app", "src", "main", "assets", "web")
    os.makedirs(downloads_dir, exist_ok=True)

    # Purge any legacy/stale BloomQuest archives or fake APKs
    stale_files = [
        "BloomQuest-Restored-Checkpoint.apk",
        "BloomQuest-v2.5.0.apk",
        "BloomQuest-Restored-Checkpoint.apk.sha256",
        "BloomQuest-v2.5.0.apk.sha256",
        "BloomQuest-Restored-Checkpoint-Android.zip",
        "bloomquest-release.zip",
        "bloomquest-dist-web.zip",
        "android_fix_patch.zip",
    ]
    for sf in stale_files:
        for folder in [downloads_dir, os.path.join(base_dir, "public"), base_dir]:
            p = os.path.join(folder, sf)
            if os.path.exists(p):
                os.remove(p)

    if not os.path.isdir(dist_dir):
        raise RuntimeError("dist/ directory not found. Run 'npm run build' first.")

    # Sync fresh dist/ into native Android assets directory before bundling Complete Release
    sync_native_web_assets(dist_dir, native_web_dir)

    offline_zip_dest = os.path.join(downloads_dir, "Cairn-v3.5.0-Offline-Web.zip")
    complete_zip_dest = os.path.join(downloads_dir, "Cairn-v3.5.0-Complete-Release.zip")

    create_web_dist_zip(offline_zip_dest, dist_dir)
    create_complete_release_zip(complete_zip_dest, base_dir)

    offline_sha = compute_sha256(offline_zip_dest)
    complete_sha = compute_sha256(complete_zip_dest)

    readme_path = os.path.join(downloads_dir, "README.txt")
    readme_content = f"""Application: Cairn — Small stones, steady days. (v3.5.0)
Package ID: io.github.mobinis.cairn (Schema v23)
Target Android SDK: 35 / Min SDK: 24
Architecture: Native Android Compose/WebView (:app) + React 19 / TypeScript / Vite / Tailwind CSS v4 (Ink & Ember)

Fresh Verified Deliverables:
- Cairn-v3.5.0-Complete-Release.zip ({os.path.getsize(complete_zip_dest) / (1024 * 1024):.2f} MB)
  Complete fresh build (dist/), React/TS source (src/), synced Android Gradle project (:app + native/),
  full documentation (docs/CAIRN_COMPLETE_DOCUMENTATION.md), and automated test suite.
  SHA-256: {complete_sha}

- Cairn-v3.5.0-Offline-Web.zip ({os.path.getsize(offline_zip_dest) / (1024 * 1024):.2f} MB)
  Production offline-first Web/PWA bundle ready for local hosting or static deployment.
  SHA-256: {offline_sha}

Note on APK Compilation:
No binary .apk file is synthesized or mocked in this package. Compile a signed/debug APK using
Android Studio or GitHub Actions (.github/workflows/build-apk.yml -> ./gradlew :app:assembleRelease).
"""
    with open(readme_path, "w") as f:
        f.write(readme_content)

    print("Fresh Cairn v3.5.0 release deliverables generated cleanly!")


if __name__ == "__main__":
    main()
