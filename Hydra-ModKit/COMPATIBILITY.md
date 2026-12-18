# Compatibility and validation

| Area | Scope in this beta |
| --- | --- |
| Quest 3 | Standard Android panel, API 29+, target 35. Large touch controls and fade navigation. Controller rays and hand pinch require OS pointer translation. No immersive OpenXR, direct hand tracking or system overlay. |
| Games | Queries visible Android launcher and Oculus VR activities. Category labels are hints. Hidden targets cannot pass the version check. |
| Mods | Hydra 1 descriptors, 120,000 bytes maximum. Only a single UTF-8 JSON object is installed. No DLL, QMOD, APK patch, loader injection, anti-cheat bypass, or access to private app storage. |
| Compatibility | Matches the target package and inclusive Android longVersionCode range. Cannot authenticate mod authors, verify schema or automatically determine the correct directory. A successful file check cannot establish in-game effects. |
| Files | Android document tree grants. Firmware must offer a picker and a provider that supports the operation. Previews first 8 KiB as text. No broad storage permission. |
| Backup | Private ZIP per tree URI, 512 MiB total uncompressed, 5,000 entries, depth 24. No empty directories, permissions or metadata. Restore takes a safety snapshot and merges files, overwriting matches. Keep independent backups. Provider failures or interruption can leave partial writes. Uninstall or clear data deletes snapshots. |
| APKs | Inspects one local APK and requests system approval via PackageInstaller. No split sets or silent installs. Settings, result callbacks or sessions may be blocked by firmware. |
| GitHub | Public repositories only, first 30 releases, up to 100 matching assets. Checks for Hydra tags vX.Y.Z or vX.Y.Z-beta with the named APK on startup after 24 hours since success. Manual check available. No auto-install. GitHub receives ordinary network requests. No device inventory or logs uploaded. |
| Device and console | Reports OS readings, display refresh rather than game FPS, battery sensor and thermal state where exposed. Console commands operate inside Hydra. No shell or system logs. |

## Package contract

See example.hydra.json. Use format hydra-1 and an id of 1–64 lowercase ASCII letters, digits, underscores or hyphens, starting with a letter or digit. Set target to the Android package, minCode and maxCode to supported builds. Only payload is serialized as compact JSON into id.json in the selected folder. The game must already read that file. Hydra refuses existing filenames. Editor saves a new copy, so remove the prior version before reusing its ID.

## Tested locally

Kotlin compilation, JVM package checks and temporary-directory file operations using a test document adapter. Checks cover build boundaries, malformed IDs, format and size rejection, update ordering, duplicate installs, changed-file protection, removal, nested binary backup, recreation and merge restore. Android resource packaging, DEX compilation, signing and verification ran locally.

## Pending on hardware

Test cold launch, resize, keyboard, hand and controller use, actual document grants across reboot, app visibility, exact provider behavior, interrupted writes, APK approval, diagnostics and live GitHub access. No headset, Android runtime, real mod package or supported game was used for the local tests.
