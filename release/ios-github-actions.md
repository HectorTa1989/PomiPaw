# iOS GitHub Actions release runbook

The repository includes [the iOS evidence workflow](../.github/workflows/ios-evidence.yml). It has three distinct paths.

| Path | Runner | Output | Purpose |
| --- | --- | --- | --- |
| Pull request | GitHub-hosted macOS | iPhone simulator screenshots and MP4 | Repeatable visual regression evidence |
| Manual physical run | Self-hosted Mac with a trusted tethered iPhone | XCTest screenshots and test result bundle | Real-device scripted touch acceptance |
| Manual protected release | GitHub-hosted macOS with protected environment | Signed IPA uploaded to TestFlight | Candidate build distribution |

## Physical iPhone runner

GitHub-hosted macOS runners do not expose a physical iPhone. To execute the `physical-iphone` job, provision a Mac that remains connected to one trusted iPhone, install the current Xcode, accept its license, sign into the developer account in Xcode, and register the GitHub Actions runner with labels `self-hosted`, `macOS`, and `ios-device`.

Connect the iPhone by cable, unlock it, tap **Trust**, enable Developer Mode, and confirm it appears in `xcrun xctrace list devices`. Put its UDID in the `IOS_DEMO_DEVICE_UDID` GitHub secret. The physical job drives the same XCTest sequence as the simulator, including tap, start, pause, resume, navigation, and paywall actions. It produces immutable XCTest screenshots as workflow artifacts.

Apple does not provide a supported unattended command that starts the iPhone’s built-in screen recording from a cloud workflow. A physical iPhone demo video therefore needs one supervised recording pass on the tethered device or a separately approved device-lab recorder. The automated simulator job does generate a complete MP4 of the same scripted interactions on every pull request.

## Screenshot and demo-video process

1. Open the repository’s **Actions** tab and run **iOS evidence**. Every pull request runs the simulator path automatically.
2. Download `ios-simulator-evidence`. It contains the MP4 and XCTest screenshot attachments.
3. Run again with **Run the scripted XCTest on the tethered self-hosted iPhone** enabled. Download `ios-physical-iphone-evidence` for real-device screenshot evidence.
4. For App Store screenshots, capture the final TestFlight candidate on each required iPhone and iPad display size. The test attachments prove UI state but are not a replacement for Apple’s final marketing screenshots.
5. For a physical-phone demo, start Screen Recording on the iPhone, run the `physical-iphone` workflow, stop the recording after the test completes, and AirDrop or export the MP4 into the release assets. Do not show sandbox purchase account emails or notification contents in the video.

## TestFlight and App Review

1. Create the GitHub `app-store-production` environment with required reviewer protection.
2. Add the names and values in [`ios/secrets/github-secrets.md`](../ios/secrets/github-secrets.md). The credential folder is currently empty. The workflow cannot infer or generate an Apple certificate, provisioning profile, or App Store Connect API key.
3. Configure `pomipaw_plus_lifetime` in App Store Connect and map it to the Qonversion entitlement before creating a TestFlight build.
4. Run **iOS evidence** manually with **Archive and upload an approved signed build to TestFlight** enabled. The environment reviewer should approve only a reviewed commit and a valid release version and build number.
5. Wait for Apple processing. Install the TestFlight build on the iPhone and manually test purchase, cancel, deferred state, restore after reinstall, timer alerts, background recovery, privacy-policy link, and accessibility.
6. In App Store Connect, attach the processed build, upload the final screenshots and preview video, complete the App Privacy, age rating, export-compliance, contact, and review-note forms, and submit the app and its first in-app purchase for review.

The workflow deliberately uploads only to TestFlight. Requesting App Review is an owner decision because it attests that the listing, policy, IAP, support information, build, and legal declarations are final.
