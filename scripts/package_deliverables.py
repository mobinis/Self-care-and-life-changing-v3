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


def create_web_dist_zip(output_zip_path, dist_dir, base_dir):
    print(f"Creating BloomQuest/Cairn Offline Web & Docs ZIP: {output_zip_path}...")
    doc_files = [
        "README.md",
        "CHANGELOG.md",
        "BETA_PROGRESS.md",
        "BETA_DECISIONS.md",
        "BETA_AUDIT.md",
    ]
    docs_dir = os.path.join(base_dir, "docs")
    with zipfile.ZipFile(output_zip_path, "w", compression=zipfile.ZIP_DEFLATED) as z:
        for root, dirs, files in os.walk(dist_dir):
            dirs[:] = [d for d in dirs if d not in ["downloads", "aistudio"]]
            for f in files:
                if f.endswith(".zip") or f.endswith(".apk") or f.endswith(".sha256"):
                    continue
                full_p = os.path.join(root, f)
                rel_p = os.path.relpath(full_p, dist_dir)
                z.write(full_p, rel_p)
        for df in doc_files:
            fpath = os.path.join(base_dir, df)
            if os.path.isfile(fpath):
                z.write(fpath, os.path.join("documentation", df))
        if os.path.isdir(docs_dir):
            for root, _, files in os.walk(docs_dir):
                for f in files:
                    full_p = os.path.join(root, f)
                    rel_p = os.path.relpath(full_p, base_dir)
                    z.write(full_p, os.path.join("documentation", rel_p))
    size_mb = os.path.getsize(output_zip_path) / (1024 * 1024)
    print(f"Offline Web & Docs ZIP created: {output_zip_path} ({size_mb:.2f} MB)")


def create_complete_release_zip(output_zip_path, base_dir):
    print(f"Creating BloomQuest/Cairn Complete Release ZIP: {output_zip_path}...")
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
        "CHANGELOG.md",
        "BETA_PROGRESS.md",
        "BETA_DECISIONS.md",
        "BETA_AUDIT.md",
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

    offline_zip_dest = os.path.join(downloads_dir, "BloomQuest-v3.5.0-Web-and-Docs.zip")
    complete_zip_dest = os.path.join(downloads_dir, "BloomQuest-v3.5.0-Source-and-AndroidCI.zip")

    create_web_dist_zip(offline_zip_dest, dist_dir, base_dir)
    create_complete_release_zip(complete_zip_dest, base_dir)

    offline_sha = compute_sha256(offline_zip_dest)
    complete_sha = compute_sha256(complete_zip_dest)

    # Write sha256 sidecars
    with open(f"{offline_zip_dest}.sha256", "w") as f:
        f.write(f"{offline_sha}  BloomQuest-v3.5.0-Web-and-Docs.zip\n")

    with open(f"{complete_zip_dest}.sha256", "w") as f:
        f.write(f"{complete_sha}  BloomQuest-v3.5.0-Source-and-AndroidCI.zip\n")

    # Also keep Cairn aliases for dual naming parity
    cairn_web = os.path.join(downloads_dir, "Cairn-v3.5.0-Offline-Web.zip")
    cairn_rel = os.path.join(downloads_dir, "Cairn-v3.5.0-Complete-Release.zip")
    shutil.copy2(offline_zip_dest, cairn_web)
    shutil.copy2(complete_zip_dest, cairn_rel)

    # Stage real compiled native/ Compose APKs into public/downloads/ when present
    native_release_apk = os.path.join(base_dir, "native", "app", "build", "outputs", "apk", "release", "app-release.apk")
    native_debug_apk = os.path.join(base_dir, "native", "app", "build", "outputs", "apk", "debug", "app-debug.apk")

    apk_lines = []
    if os.path.isfile(native_release_apk):
        cairn_rel_apk = os.path.join(downloads_dir, "Cairn-v3.5.0-release.apk")
        bq_rel_apk = os.path.join(downloads_dir, "BloomQuest-v3.5.0-release.apk")
        shutil.copy2(native_release_apk, cairn_rel_apk)
        shutil.copy2(native_release_apk, bq_rel_apk)
        rel_sha = compute_sha256(cairn_rel_apk)
        with open(f"{cairn_rel_apk}.sha256", "w") as f:
            f.write(f"{rel_sha}  Cairn-v3.5.0-release.apk\n")
        with open(f"{bq_rel_apk}.sha256", "w") as f:
            f.write(f"{rel_sha}  BloomQuest-v3.5.0-release.apk\n")
        apk_lines.append(
            f"- Cairn-v3.5.0-release.apk ({os.path.getsize(cairn_rel_apk) / (1024 * 1024):.2f} MB)\n"
            f"  Official Signed Release APK compiled directly from native/ Kotlin + Jetpack Compose (build.gradle.kts).\n"
            f"  SHA-256: {rel_sha}"
        )

    if os.path.isfile(native_debug_apk):
        cairn_dbg_apk = os.path.join(downloads_dir, "Cairn-v3.5.0-debug.apk")
        bq_dbg_apk = os.path.join(downloads_dir, "BloomQuest-v3.5.0-debug.apk")
        shutil.copy2(native_debug_apk, cairn_dbg_apk)
        shutil.copy2(native_debug_apk, bq_dbg_apk)
        dbg_sha = compute_sha256(cairn_dbg_apk)
        with open(f"{cairn_dbg_apk}.sha256", "w") as f:
            f.write(f"{dbg_sha}  Cairn-v3.5.0-debug.apk\n")
        with open(f"{bq_dbg_apk}.sha256", "w") as f:
            f.write(f"{dbg_sha}  BloomQuest-v3.5.0-debug.apk\n")
        apk_lines.append(
            f"- Cairn-v3.5.0-debug.apk ({os.path.getsize(cairn_dbg_apk) / (1024 * 1024):.2f} MB)\n"
            f"  Debug build compiled from native/ Kotlin + Jetpack Compose.\n"
            f"  SHA-256: {dbg_sha}"
        )

    apk_section = "\n\n".join(apk_lines) if apk_lines else (
        "- No local APK binary found yet. Compile via ./native/gradlew -p native assembleRelease or .github/workflows/native.yml."
    )

    readme_path = os.path.join(downloads_dir, "README.txt")
    readme_content = f"""Application: Cairn (BloomQuest) — Small stones, steady days. (v3.5.0)
Package ID: io.github.mobinis.cairn (versionCode 35)
Target Android SDK: 36 / Min SDK: 26 (Pure Native Kotlin/Compose in native/)
Web Architecture: React 19 / TypeScript / Vite / Tailwind CSS v4 (Ink & Ember)

Fresh Verified Deliverables:
{apk_section}

- BloomQuest-v3.5.0-Source-and-AndroidCI.zip ({os.path.getsize(complete_zip_dest) / (1024 * 1024):.2f} MB)
  Complete fresh React/TS source (src/), official native/ Kotlin Compose project (build.gradle.kts),
  GitHub Actions CI (.github/workflows/native.yml), docs, and test suite.
  SHA-256: {complete_sha}

- BloomQuest-v3.5.0-Web-and-Docs.zip ({os.path.getsize(offline_zip_dest) / (1024 * 1024):.2f} MB)
  Production offline-first Web/PWA bundle (dist/) and documentation ready for deployment.
  SHA-256: {offline_sha}
"""
    with open(readme_path, "w") as f:
        f.write(readme_content)

    # Sync packaged public/downloads/* into dist/downloads/ for production node server parity
    dist_downloads_dir = os.path.join(dist_dir, "downloads")
    os.makedirs(dist_downloads_dir, exist_ok=True)
    for fname in os.listdir(downloads_dir):
        src_p = os.path.join(downloads_dir, fname)
        if os.path.isfile(src_p):
            shutil.copy2(src_p, os.path.join(dist_downloads_dir, fname))

    print("Fresh v3.5.0 release deliverables generated cleanly!")


if __name__ == "__main__":
    main()
