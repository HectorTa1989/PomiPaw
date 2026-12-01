# iOS evidence folders

GitHub Actions runners cannot access this Windows workspace directly. The workflow uploads evidence as GitHub Actions artifacts, and this repository keeps these folders as the local destination after download.

| Workflow artifact | Download destination |
| --- | --- |
| `ios-simulator-evidence` | `ios/screenshots/simulator` and `ios/demo/simulator` |
| `ios-physical-iphone-evidence` | `ios/screenshots/physical-iphone` |

After an **iOS evidence** workflow run succeeds, authenticate GitHub CLI and download its artifacts into this workspace:

```powershell
gh auth login
.\ios\download-evidence.ps1 -RunId 123456789 -Source simulator
.\ios\download-evidence.ps1 -RunId 123456789 -Source physical
```

The simulator artifact contains the automatically recorded MP4. The physical-iPhone artifact contains XCTest screenshot attachments. A physical-phone screen-recording MP4 must be started and stopped on the iPhone during the self-hosted workflow run, then copied into `ios/demo/physical-iphone`.
