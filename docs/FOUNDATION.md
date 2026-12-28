# Personal fork foundation

This project is based on [FOSS Browser](https://codeberg.org/Gaukler_Faun/FOSS_Browser), by Gaukler Faun and its contributors. Preserve the complete history and existing copyright, third-party notices and license files. The upstream project states GPL-3.0-or-later; see `LICENSE.md` and `COPYING`. Distributors must satisfy applicable source, license and attribution requirements.

## Build

Install JDK 21, Android SDK Platform 37.0 and Build Tools 36.0.0 and 37.0.0. Set `ANDROID_HOME` to the SDK directory (or use Android Studio's local SDK configuration). From the repository root run:

```sh
bash gradlew --no-daemon assembleDebug testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/`. The wrapper downloads the upstream-configured Gradle distribution. CI runs the same commands and uploads a debug APK. Unit-test tasks can succeed with no tests; see the CI output for actual test coverage. Device or emulator testing is separate.

## Application identity and signing

The unmodified upstream currently uses `de.baumann.browser`. A debug APK uses an automatically generated debug key, is for testing only, and cannot update an upstream installation signed by a different key. Do not treat the debug key or package ID as the permanent personal release identity.

The planned permanent personal application ID is `io.github.leroi420.foss`, based on the owner’s GitHub identity. The current build remains unchanged at the upstream ID; apply the personal ID before the first personal release. Create a dedicated release signing key on a trusted owner-controlled machine. Store the keystore and recovery copies encrypted and separately from the repository, with passwords in a password manager. Record the certificate SHA-256 fingerprint and back up the key securely. Keep the same application ID and signing identity for future updates; loss of the key can prevent normal updates. Configure any release automation using protected GitHub secrets and restricted environments, without committing the keystore or secrets. Verify signed APKs using Android build tools. No release key has yet been generated or configured.

## Remotes and branches

`upstream` refers to the original Codeberg repository. Once GitHub authentication is available, create the owner's repository and configure it as `origin`; push the preserved history and tags. Keep `main` stable, develop on feature branches when necessary, and verify CI before integrating changes.
