# GitHub configuration inventory

The names below are the complete iOS CI configuration set. Keep all values out of source control and put deployment secrets behind the protected GitHub environment `app-store-production`.

## Repository secrets

| Name | Source | Used for |
| --- | --- | --- |
| `IOS_CERTIFICATE_P12_BASE64` | Base64 of an Apple Distribution `.p12` | Signing an App Store archive |
| `IOS_CERTIFICATE_PASSWORD` | Password chosen when the `.p12` was exported | Importing the certificate into the temporary keychain |
| `IOS_PROVISIONING_PROFILE_BASE64` | Base64 of the App Store `.mobileprovision` | Embedding the release provisioning profile |
| `ASC_KEY_P8_BASE64` | Base64 of the App Store Connect API key `.p8` | TestFlight upload authentication |
| `ASC_KEY_ID` | App Store Connect API key ID | TestFlight upload authentication |
| `ASC_ISSUER_ID` | App Store Connect issuer ID | TestFlight upload authentication |
| `IOS_TEAM_ID` | Apple Developer Program team ID | Signing and export |
| `IOS_DEMO_DEVICE_UDID` | Tethered iPhone UDID | Physical-device XCTest job |

## Repository variables

| Name | Value |
| --- | --- |
| `IOS_BUNDLE_ID` | `app.pomipaw.teahouse`, unless the registered App ID differs |
| `IOS_PROFILE_NAME` | Exact App Store provisioning-profile name |
| `POMIPAW_QONVERSION_KEY` | Qonversion public SDK project key. It is not a private secret. |
| `POMIPAW_PRIVACY_URL` | Published, public HTTPS privacy-policy URL |

## Before adding a credential

1. Enroll the account holder in the Apple Developer Program and create the explicit App ID.
2. Create an **Apple Distribution** certificate and an App Store provisioning profile for that App ID. Export only the certificate with its private key as a password-protected `.p12`.
3. In App Store Connect, create an API key with the least role that can upload builds. Record its key ID and issuer ID, then download the `.p8` once.
4. Base64 encode files locally. Do not paste their contents into a pull request, issue, workflow log, or chat.
5. Add secrets and variables at `Settings` → `Secrets and variables` → `Actions`. Scope release secrets to the protected `app-store-production` environment.
6. Rotate the API key or certificate immediately if it is ever committed, logged, or shared outside the authorized release channel.

The public Qonversion project key and public privacy-policy URL still must be correct in production builds. They are configuration values rather than credentials.
