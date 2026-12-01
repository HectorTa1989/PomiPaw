# Local iOS credentials

This directory is deliberately empty. Never commit Apple certificates, provisioning profiles, App Store Connect private keys, or passwords.

Use the local filenames below only while exporting the corresponding GitHub repository secrets. The workflow expects base64-encoded binary files, with no line wrapping.

```powershell
$cert = [Convert]::ToBase64String([IO.File]::ReadAllBytes('ios/secrets/AppleDistribution.p12'))
$profile = [Convert]::ToBase64String([IO.File]::ReadAllBytes('ios/secrets/Pomipaw_AppStore.mobileprovision'))
$apiKey = [Convert]::ToBase64String([IO.File]::ReadAllBytes('ios/secrets/AuthKey_ABC123DEFG.p8'))
```

Paste the three resulting values into GitHub repository secrets named `IOS_CERTIFICATE_P12_BASE64`, `IOS_PROVISIONING_PROFILE_BASE64`, and `ASC_KEY_P8_BASE64`. Set passwords and identifiers in the names described in [`github-secrets.md`](github-secrets.md). Remove downloaded credential files when the upload is complete.
