# Native release guide

Pomipaw 1.0 starts with a free timer, tea collection, journal, one room theme, and rain. Pomipaw Plus is a one-time unlock for two lighting themes and two soundscapes. All purchases use the platform store. The apps share artwork and product naming. Focus history is local to each installation.

## Purchase configuration

1. Register `app.pomipaw.teahouse` on both stores, or update both native targets before creating the store records if a different identifier is needed.
2. Create the App Store Connect **non-consumable** and the Play Console **one-time product** with ID `pomipaw_plus_lifetime`. Set the store price, add localizations, and activate the Play purchase option. Submit Apple’s first in-app purchase alongside the first app version.
3. Connect both store apps to one Qonversion project with the platform credentials and server notifications described in Qonversion’s dashboard. Keep store service credentials in the vendor dashboards or a secret manager. Use only the **public SDK project key** in native build settings.
4. In Qonversion, create product `pomipaw_plus_lifetime`, map both store IDs, and attach it to entitlement `pomipaw_plus`. Both apps request that product directly and display the store’s localized price. Update prices and availability in the store consoles without changing the UI code. New premium features or a purchase type change require an app update.
5. Test purchase, canceled purchase, pending approval, restoration after reinstall, and revocation in store testing. The apps intentionally have no account. Restore uses the same Apple or Google store account. A purchase on one platform does not automatically transfer to the other.

Qonversion publishes a free tier through $7,000 monthly tracked revenue, then charges 0.8% of total tracked revenue. RevenueCat’s plan is free through $2,500, then charges 1% of total tracked revenue. The native Qonversion adapters are isolated in `PlusStore.swift` and `PlusStore.kt`. This app does not integrate ad attribution or the paywall builder.

## iOS

Build with Xcode 26 or newer and a supported iOS SDK on macOS. The application deployment target is iOS 17. Open `ios/Pomipaw.xcodeproj`, select the Pomipaw scheme, and set the developer team for the app target. Set these build settings for Release, or provide them as `xcodebuild` build-setting overrides.

- `POMIPAW_QONVERSION_KEY` is the public project key.
- `POMIPAW_PRIVACY_URL` is the published HTTPS privacy policy.
- `DEVELOPMENT_TEAM` identifies the signing team.

Build for a simulator first. Test iPhone and iPad, VoiceOver, large text, backgrounding, interrupting a session, and notification permission. Archive a device build and validate it in Xcode Organizer before uploading to TestFlight. Verify payment and restore in TestFlight before submitting. Review Xcode’s aggregated privacy report, including Qonversion’s manifest, before answering the App Privacy questionnaire.

## Android

Use JDK 17, Android SDK platform 36, and Build Tools 36.0.0. Run the wrapper from `android/`. Windows uses `gradlew.bat` in place of `./gradlew`.

```sh
./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleDebug
```

Register for Play App Signing. Copy `signing.properties.example` to the ignored `signing.properties`, then fill in the upload key details. Supply the public project key and HTTPS privacy policy as `POMIPAW_QONVERSION_KEY` and `POMIPAW_PRIVACY_URL` via environment variables or Gradle properties.

```sh
./gradlew :app:verifyStoreConfig :app:bundleRelease
```

Upload the signed `app/build/outputs/bundle/release/app-release.aab` to internal testing. Test purchase and restore from the Play-installed release package with license testers. The debug app adds a package suffix and is for core feature QA. Test a timer while the app is backgrounded and the phone is idle. Android schedules alerts inexactly under power restrictions. The timer uses the saved deadline to reconcile immediately on reopen. Android may suppress alarms after force-stop or reboot until the app next opens.

## Submission

- Publish the reviewed privacy policy and a support page with the operator’s current contact information. Use the same policy URL in both apps and both listings.
- Complete the store privacy, data safety, age rating, content, audience, app access, and ad disclosures from the exact signed builds and final vendor configuration. Purchases use Qonversion so production declarations must cover its data handling.
- Use the prepared listing copy and Play icon and feature graphic in this folder. Capture store screenshots from the final native builds, including iPad if distributing for iPad. Use the Plus screen with a live sandbox price for the Apple in-app purchase review screenshot.
- Verify the paid-app agreements, tax and banking setup, in-app product availability, the signed packages, and the store listing. Complete any required Play closed testing before requesting production access.
- Uploading from the developer accounts, agreeing to terms, and sending either app to review are owner actions.

## References

- [Qonversion pricing](https://qonversion.io/pricing) and [RevenueCat pricing](https://www.revenuecat.com/pricing)
- [Apple SDK requirements](https://developer.apple.com/news/upcoming-requirements/) and [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- [Google Play target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878) and [Billing Library deadlines](https://developer.android.com/google/play/billing/deprecation-faq.html)
- [Play testing requirements for newer personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465)
