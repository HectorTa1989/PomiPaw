import Foundation

enum SessionMode: String, Codable, CaseIterable, Identifiable {
    case focus = "Focus", rest = "Break"
    var id: String { rawValue }
}

enum Tea: String, Codable, CaseIterable, Identifiable {
    case chamomile, strawberry, citrus, lavender, blueberry, cocoa
    var id: String { rawValue }
    var name: String {
        switch self {
        case .chamomile: return "Honey chamomile"
        case .strawberry: return "Strawberry cream"
        case .citrus: return "Citrus sunshine"
        case .lavender: return "Lavender hush"
        case .blueberry: return "Blueberry mist"
        case .cocoa: return "Starlight cocoa"
        }
    }
}

enum Light: String, Codable, CaseIterable, Identifiable {
    case sun = "Sunbeam", dusk = "Peach twilight", night = "Moonlit"
    var id: String { rawValue }
}

enum Sound: String, Codable, CaseIterable, Identifiable {
    case quiet, rain, forest, hearth
    var id: String { rawValue }
    var label: String { rawValue.capitalized }
}

struct Run: Codable {
    let id: UUID
    let mode: SessionMode
    let tea: Tea
    let target: TimeInterval?
    var elapsed: TimeInterval = 0
    var began: Date?

    func duration(at now: Date) -> TimeInterval {
        elapsed + (began.map { max(0, now.timeIntervalSince($0)) } ?? 0)
    }

    var deadline: Date? {
        guard let target, let began else { return nil }
        return began.addingTimeInterval(target - elapsed)
    }
}

struct Brew: Codable, Identifiable {
    let id: UUID
    let tea: Tea
    let seconds: TimeInterval
    let ended: Date

    var minutes: Int { Int(seconds / 60) }
}

struct Studio: Codable {
    var mode: SessionMode = .focus
    var focusMinutes = 25
    var breakMinutes = 5
    var countUp = false
    var tea: Tea = .chamomile
    var light: Light = .sun
    var sound: Sound = .quiet
    var alerts = false
    var run: Run?
    var brews: [Brew] = []
    var leaves = 0
    var owned: Set<Tea> = []
    var display: Tea?
    var reward: Brew?

    var openEnded: Bool { mode == .focus && countUp }
    var minutes: Int { mode == .focus ? focusMinutes : breakMinutes }

    func timer(at now: Date) -> Int {
        if let run {
            let elapsed = run.duration(at: now)
            return run.target.map { Int(ceil(max(0, $0 - elapsed))) } ?? Int(elapsed)
        }
        return openEnded ? 0 : minutes * 60
    }

    mutating func toggle(at now: Date) {
        if var current = run {
            if current.began == nil { current.began = now }
            else {
                current.elapsed = current.duration(at: now)
                current.began = nil
            }
            run = current
        } else {
            run = Run(id: UUID(), mode: mode, tea: tea,
                      target: openEnded ? nil : Double(minutes * 60), began: now)
        }
    }

    @discardableResult
    mutating func finish(at now: Date, manual: Bool = false) -> Bool {
        guard let run else { return false }
        let elapsed = run.duration(at: now)
        let expired = run.target.map { elapsed >= $0 } ?? false
        guard expired || manual else { return false }
        self.run = nil
        if run.mode == .rest { mode = .focus }
        if run.mode == .focus && (expired || (run.target == nil && elapsed >= 60)) {
            let brew = Brew(id: run.id, tea: run.tea, seconds: run.target ?? elapsed,
                            ended: run.deadline ?? now)
            brews.insert(brew, at: 0)
            leaves += brew.minutes
            reward = brew
        }
        return true
    }
}
