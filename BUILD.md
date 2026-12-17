# Build and CI

## Local build

Install JDK 17, Android SDK Platform 36, and Gradle 8.13. Accept SDK licenses, then run:

```sh
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
gradle :app:lintDebug
```

The APK path is `app/build/outputs/apk/debug/app-debug.apk`. CI uses the Gradle 8.13 distribution directly because this generated checkout does not include `gradle-wrapper.jar`.

## GitHub Actions

`.github/workflows/android-build.yml` configures JDK and Android SDK, runs unit tests and lint, assembles the debug APK, and uploads it as an artifact. It does not sign release builds. To enable signing, add signing credentials as GitHub Secrets and keep all keystores outside the repository.
