import os
import zipfile
import hashlib


def create_android_source_zip(output_zip_path, base_dir):
    print(f"Creating real Android (:app) Gradle project ZIP: {output_zip_path}...")
    include_dirs = ["app", "native", "gradle", ".github"]
    include_files = [
        "build.gradle.kts",
        "settings.gradle.kts",
        "gradle.properties",
        "gradlew",
        "gradlew.bat",
        "firebase-applet-config.json",
    ]
    exclude_dirs = {".gradle", "build", ".idea", "downloads", "node_modules"}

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
                    if f.endswith(".zip") or f.endswith(".apk"):
                        continue
                    full_p = os.path.join(root, f)
                    rel_p = os.path.relpath(full_p, base_dir)
                    z.write(full_p, rel_p)

    size_mb = os.path.getsize(output_zip_path) / (1024 * 1024)
    print(f"Android project ZIP created: {output_zip_path} ({size_mb:.2f} MB)")


def create_web_dist_zip(output_zip_path, dist_dir):
    print(f"Creating Web distribution ZIP: {output_zip_path}...")
    with zipfile.ZipFile(output_zip_path, "w", compression=zipfile.ZIP_DEFLATED) as z:
        for root, dirs, files in os.walk(dist_dir):
            dirs[:] = [d for d in dirs if d not in ["downloads", "aistudio"]]
            for f in files:
                if f.endswith(".zip") or f.endswith(".apk"):
                    continue
                full_p = os.path.join(root, f)
                rel_p = os.path.relpath(full_p, dist_dir)
                z.write(full_p, rel_p)
    size_mb = os.path.getsize(output_zip_path) / (1024 * 1024)
    print(f"Web distribution ZIP created: {output_zip_path} ({size_mb:.2f} MB)")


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
    os.makedirs(downloads_dir, exist_ok=True)

    # Clean up stale fake/obsolete download artifacts so /downloads only hosts real verified bundles
    stale_files = [
        "BloomQuest-Restored-Checkpoint.apk",
        "BloomQuest-v2.5.0.apk",
        "BloomQuest-Restored-Checkpoint.apk.sha256",
        "BloomQuest-v2.5.0.apk.sha256",
        "android_fix_patch.zip",
    ]
    for sf in stale_files:
        for folder in [downloads_dir, base_dir]:
            p = os.path.join(folder, sf)
            if os.path.exists(p):
                os.remove(p)

    for root_stale in ["bloomquest-dist-web.zip"]:
        p = os.path.join(base_dir, root_stale)
        if os.path.exists(p):
            os.remove(p)

    android_zip_dest = os.path.join(downloads_dir, "BloomQuest-Restored-Checkpoint-Android.zip")
    web_zip_dest = os.path.join(downloads_dir, "bloomquest-release.zip")

    if not os.path.isdir(dist_dir):
        raise RuntimeError("dist/ directory not found. Run 'npm run build' first.")

    create_android_source_zip(android_zip_dest, base_dir)
    create_web_dist_zip(web_zip_dest, dist_dir)

    android_sha = compute_sha256(android_zip_dest)
    web_sha = compute_sha256(web_zip_dest)

    readme_path = os.path.join(downloads_dir, "README.txt")
    readme_content = f"""Application: BloomQuest (Self-Care & Life Sanctuary)
Package ID: com.aistudio.selfcarehero.kzpvqw (versionCode 2, versionName 1.7-v5, Schema v22)
Target Android SDK: 35 / Min SDK: 24
Architecture: Native Android Compose/WebView (:app) + React 19 / TypeScript / Vite / Tailwind CSS v4

Included Verified Deliverables:
- BloomQuest-Restored-Checkpoint-Android.zip ({os.path.getsize(android_zip_dest) / (1024 * 1024):.2f} MB)
  Complete Android Studio / Gradle (:app) project with synced app/src/main/assets/web/ bundle
  and GitHub Actions CI workflow (.github/workflows/build-apk.yml).
  SHA-256: {android_sha}

- bloomquest-release.zip ({os.path.getsize(web_zip_dest) / (1024 * 1024):.2f} MB)
  Production offline-first Web/PWA bundle.
  SHA-256: {web_sha}

Note on APK Compilation:
No binary .apk file is synthesized or mocked in this package. Compile a signed/debug APK using
Android Studio or GitHub Actions (.github/workflows/build-apk.yml -> ./gradlew :app:assembleRelease).
"""
    with open(readme_path, "w") as f:
        f.write(readme_content)

    print("Verified project ZIP deliverables generated cleanly!")


if __name__ == "__main__":
    main()

