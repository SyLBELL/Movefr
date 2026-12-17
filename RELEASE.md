# Release procedure

1. Run the CI workflow and confirm unit tests, lint, and debug APK upload succeed.
2. For a public release, review data-provider terms and configure Android app signing with a private keystore outside the repository.
3. Store signing values in GitHub Secrets, add a release signing configuration, and build a signed release APK/AAB.
4. Create a version tag such as `v1.0.0`, attach the signed artifact to a GitHub Release, and include provider attribution and known limitations.

The current workflow produces an unsigned debug APK only. No signing credentials or release key are included.
