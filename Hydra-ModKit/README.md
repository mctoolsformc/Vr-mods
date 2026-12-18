# Hydra ModKit · 1.0.0-beta

Native Kotlin Android panel for Quest 3. Package com.hydra.modkit, build 1, tag v1.0.0-beta. The app works offline except for GitHub downloads and update checks. No ads, analytics SDKs, root or background server.

## Install

1. Verify the APK with sha256sum -c Hydra-ModKit-Public-Beta.apk.sha256 from the download folder. The signing certificate SHA-256 is 55fd6b61d2b7fbe19f0c0632b9067838241dfff5a0e99d7d49a37c787cd5f74e.
2. If the headset offers an authorized APK installer, open the APK there. Otherwise enable developer mode on your own headset, connect USB, approve debugging and use adb install -r Hydra-ModKit-Public-Beta.apk. Disconnect after installation.
3. Open Hydra ModKit from Unknown Sources where available. Firmware or device management may disable sideloading or system pickers. No PC is required during normal use.

## Install a configuration mod

Read COMPATIBILITY.md first. No specific commercial game has been verified. Confirm that the developer explicitly supports an external JSON file, its filename, schema and target directory. Never point a mod at an unrelated folder.

1. Close the game. Under Files choose the supported directory. In Backups take a snapshot.
2. Under Games select a visible target to start an Editor template. Alternatively import a .hydra.json file in Mods, or enter a public owner/repository on GitHub and select a release asset.
3. In Editor review the target, numeric build range and payload, check compatibility, then save to Mods. The example is illustrative and targets a nonexistent package. Export creates a shareable descriptor.
4. In Mods select Install & enable. Verify installation, reopen the game and check the result. Disable removes the matching file and retains the saved package. Uninstall removes both. Export before replacing an existing ID. Disable before uninstalling Hydra itself.
5. If the file has changed, Hydra refuses removal. Preserve your changes externally before restoring the original bytes. Regrant access if necessary.

## Build on Linux x86-64

Use JDK 21, Bash, curl, zip and unzip. Run from the directory containing build.sh with a writable parent. Review and accept applicable Android SDK terms before downloading. The scripts pin downloaded tool hashes.

```bash
bash prepare.sh
read -rs -p 'Keystore password: ' STORE_PASS
export STORE_PASS
# Only for a NEW signing identity
keytool -genkeypair -alias hydra -keystore ../hydra.p12 -storepass:env STORE_PASS -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Hydra ModKit"
bash build.sh
unset STORE_PASS
```

Keep the original key and password private for upgrades. Increase versionCode and versionName and update the comparison in Core.kt for future versions. CI builds use a disposable certificate. The release job verifies the separately signed original in Hydra-ModKit/release and publishes only on the designated main push. In a fresh repository place the source under Hydra-ModKit and the workflow under .github/workflows at repository root.

## Verification

The build compiles Kotlin against Android 35, runs JVM checks, excludes tests, creates DEX, packages resources, aligns, signs and verifies. See COMPATIBILITY.md for the limits of these checks.
