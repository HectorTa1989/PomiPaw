import SwiftUI
import UserNotifications
import AVFoundation

@main
struct PomipawApp: App {
    @StateObject private var studio = StudioStore()
    @StateObject private var shop = PlusStore()

    var body: some Scene {
        WindowGroup {
            Teahouse()
                .environmentObject(studio)
                .environmentObject(shop)
                .preferredColorScheme(.light)
        }
    }
}

@MainActor
final class StudioStore: ObservableObject {
    @Published private(set) var data = Studio()
    @Published var notice: String?
    private let path: URL
    private let notifications = UNUserNotificationCenter.current()
    private let alertID = "pomipaw.session"
    private var audio: AVAudioPlayer?
    private var playing: Sound?
    private var active = false
    private var plus = false
    private var alertRevision = 0

    init() {
        let root = URL.applicationSupportDirectory.appendingPathComponent("Pomipaw")
        path = root.appendingPathComponent("studio-v1.json")
        do {
            try FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
            if FileManager.default.fileExists(atPath: path.path) {
                data = try JSONDecoder().decode(Studio.self, from: Data(contentsOf: path))
            }
        } catch {
            notice = "Saved progress could not be opened."
        }
    }

    func change(_ update: (inout Studio) -> Void) {
        var next = data
        update(&next)
        do {
            try JSONEncoder().encode(next).write(to: path, options: .atomic)
            data = next
            updateAudio()
        } catch {
            notice = "Progress could not be saved. Check available storage and try again."
        }
    }

    func settle() {
        guard let deadline = data.run?.deadline, deadline <= Date() else { return }
        end(manual: false)
    }

    func toggle() {
        settle()
        guard data.reward == nil else { return }
        change { $0.toggle(at: Date()) }
        schedule()
    }

    func end(manual: Bool = true) {
        change { $0.finish(at: Date(), manual: manual) }
        schedule()
    }

    func collect(rest: Bool) {
        change {
            $0.reward = nil
            if rest {
                $0.mode = .rest
                $0.toggle(at: Date())
            }
        }
        schedule()
    }

    func setActive(_ active: Bool) {
        self.active = active
        if active { settle(); schedule() }
        updateAudio()
    }

    func setPlus(_ value: Bool) {
        plus = value
        updateAudio()
    }

    func setAlerts(_ enabled: Bool) async {
        if enabled {
            let allowed = (try? await notifications.requestAuthorization(options: [.alert, .sound])) == true
            if !allowed {
                notice = "Allow Pomipaw notifications in Settings to receive timer alerts."
                return
            }
        }
        change { $0.alerts = enabled }
        schedule()
    }

    private func schedule() {
        alertRevision += 1
        let revision = alertRevision
        notifications.removePendingNotificationRequests(withIdentifiers: [alertID])
        guard data.alerts, let run = data.run, let deadline = run.deadline,
              deadline > Date() else { return }
        let content = UNMutableNotificationContent()
        content.title = run.mode == .focus ? "Your tea is ready!" : "Break complete"
        content.body = "Pomi is waiting in the teahouse."
        content.sound = .default
        let trigger = UNTimeIntervalNotificationTrigger(
            timeInterval: max(1, deadline.timeIntervalSinceNow), repeats: false
        )
        let request = UNNotificationRequest(identifier: alertID, content: content, trigger: trigger)
        notifications.add(request) { [weak self] error in
            guard error != nil else { return }
            Task { @MainActor in
                guard let self, self.alertRevision == revision else { return }
                self.notice = "The timer alert could not be scheduled."
            }
        }
    }

    private func updateAudio() {
        let sound = data.sound
        guard active, sound != .quiet, plus || sound == .rain else {
            audio?.stop()
            audio = nil
            playing = nil
            return
        }
        guard playing != sound else { return }
        if let url = Bundle.main.url(forResource: sound.rawValue, withExtension: "wav", subdirectory: "Audio") {
            audio?.stop()
            try? AVAudioSession.sharedInstance().setCategory(.ambient, options: [.mixWithOthers])
            audio = try? AVAudioPlayer(contentsOf: url)
            audio?.numberOfLoops = -1
            audio?.volume = 0.75
            audio?.play()
            playing = sound
        }
    }
}
