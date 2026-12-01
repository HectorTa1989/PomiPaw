# Pomipaw Focus Teahouse

Pomi is a red panda who makes tea while you focus. Choose a blend, set a timer, and tap **Start focus**. Pause whenever you like. Completing a session adds a cup to your tea shelf and earns one tea leaf per focused minute. Tap the leaf balance to display keepsakes or change the studio lighting.

## Open on this computer

Run `npm start` with Node.js 22 or newer, then open [Pomipaw](http://127.0.0.1:4173/). The app has no runtime package dependencies. Run `npm test` for the timer regression suite.

## Use on a phone

For the installable web version, serve the contents of `www/` from an HTTPS static host and open its address on the phone. On iPhone, use Safari’s **Share → Add to Home Screen**. Android browsers with installation support offer **Install app**. After the first online load finishes, the app can reopen offline. The local preview address belongs to the computer running the server.

## Native mobile apps

The iOS app uses SwiftUI and the Android app uses Kotlin and Jetpack Compose. Both run their focus timers, journals, and animations locally. The optional Pomipaw Plus unlock uses Qonversion with a one-time store purchase.

See [the native release guide](release/README.md) for signing, store product setup, privacy configuration, and submission QA. The previous web preview remains available for browser use.

## Timer and progress

- **Countdown** supports 1–180 minutes. Finishing the countdown records a cup. Ending it early discards that brew.
- **Count up** records a cup when you choose **Finish focus** after at least one minute.
- **Breaks** have their own duration and resting animation. They earn no focus credit.
- The journal groups completed brews by local calendar day. Progress stays in the current browser profile or native installation. Clearing app data also clears the journal.
- The tea room respects the device’s reduced-motion preference. Pomi responds to a tap with a wave.

The original room, mascot poses, and six teacups were made with built-in ImageGen. The supplied screenshots and clip informed the pacing of the idle, work, rest, and reward states.

For the native iOS delivery workflow, screenshot/video evidence, physical-device acceptance, TestFlight setup, and App Review handoff, see [the iOS GitHub Actions runbook](release/ios-github-actions.md).

<details>
<summary>ImageGen art direction and project assets</summary>

- **Studio**, saved as `www/assets/studio.webp`. Wide storybook tea atelier, arched window over mint hills, writing desk, sage cabinet and copper kettle. Leave an empty oval terracotta rug in the foreground for the animated character. Use warm gouache and colored-pencil textures.
- **Pomi**, saved as `www/assets/pomi.webp`. A sitting baby red panda with cream crescent eyebrows, cocoa paws, a large striped tail, gingham neckerchief, and golden sprig pin. Give Pomi a celadon teacup, an oversized fluffy head, and a transparent background.
- **Action poses**, saved as `ready.webp`, `pour.webp`, `nap.webp`, and `wave.webp` in the same folder. Use Pomi’s portrait as the identity reference. Prepare the teapot, tip it to pour, curl up asleep, and wave with a flower.
- **Tea collection**, saved as six named cup images in the same folder. Paint a sage daisy cup, pink strawberry cup, lemon mug, lavender teacup, blueberry cup, and cocoa cup with a star biscuit. Keep each cup isolated with a matching saucer.

</details>

