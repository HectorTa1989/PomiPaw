import SwiftUI

private let paper = Color(red: 0.98, green: 0.965, blue: 0.925)
private let ink = Color(red: 0.27, green: 0.23, blue: 0.18)
private let sage = Color(red: 0.30, green: 0.39, blue: 0.27)

private func leaves(_ count: Int) -> String {
    count == 1 ? "1 tea leaf" : "\(count) tea leaves"
}

private func cups(_ count: Int) -> String {
    count == 1 ? "1 cup" : "\(count) cups"
}

struct Teahouse: View {
    @EnvironmentObject private var studio: StudioStore
    @EnvironmentObject private var shop: PlusStore
    @Environment(\.scenePhase) private var phase
    @State private var showPlus = false
    private let tick = Timer.publish(every: 0.3, on: .main, in: .common).autoconnect()

    var body: some View {
        TabView {
            NavigationStack {
                TeaRoom(showPlus: $showPlus)
                    .navigationTitle("Pomipaw")
                    .toolbar {
                        ToolbarItem(placement: .primaryAction) {
                            Button("Plus", systemImage: "sparkles") { showPlus = true }
                                .labelStyle(.iconOnly)
                                .accessibilityLabel("Pomipaw Plus")
                                .accessibilityIdentifier("open-plus")
                        }
                    }
            }
            .tabItem { Label("Tea room", systemImage: "house") }
            NavigationStack { TeaShelf().navigationTitle("Tea shelf") }
                .tabItem { Label("Tea shelf", systemImage: "cup.and.saucer") }
            NavigationStack { Journal().navigationTitle("Journal") }
                .tabItem { Label("Journal", systemImage: "book.closed") }
        }
        .tint(sage)
        .sheet(isPresented: $showPlus) { Paywall() }
        .alert("Pomipaw", isPresented: Binding(
            get: { studio.notice != nil },
            set: { if !$0 { studio.notice = nil } }
        )) { Button("OK") { studio.notice = nil } } message: { Text(studio.notice ?? "") }
        .onChange(of: phase) { value in
            studio.setActive(value == .active)
            if value == .active { shop.refresh() }
        }
        .onReceive(tick) { _ in
            if phase == .active { studio.settle() }
        }
        .onChange(of: shop.unlocked) { studio.setPlus($0) }
        .task {
            studio.setActive(phase == .active)
            shop.refresh()
        }
    }
}

private struct TeaRoom: View {
    @EnvironmentObject var studio: StudioStore
    @EnvironmentObject var shop: PlusStore
    @Binding var showPlus: Bool
    @State private var settings = false
    @State private var endPrompt = false
    @State private var greeting = false
    @State private var greetingTask: Task<Void, Never>?

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    Text("Pomi’s tea room").font(.system(.title2, design: .serif).bold())
                    Spacer()
                    Label("\(studio.data.leaves)", systemImage: "leaf")
                        .font(.subheadline.bold()).accessibilityLabel(leaves(studio.data.leaves))
                }
                RoomArt(data: studio.data, plus: shop.unlocked, greeting: greeting) {
                    greetingTask?.cancel()
                    greeting = true
                    greetingTask = Task {
                        try? await Task.sleep(for: .seconds(2))
                        if !Task.isCancelled { greeting = false }
                    }
                }
                Text(greeting ? "A flower for you!" :
                        studio.data.mode == .rest ? "Let’s rest our paws." :
                        studio.data.run == nil ? "I put the kettle on. Ready when you are!" :
                        studio.data.run?.began == nil ? "Take your time. Your tea can wait." :
                        "I’ll mind the teapot while you focus.")
                    .font(.callout).foregroundStyle(ink.opacity(0.85))
                timerCard
                Button { settings = true } label: { Label("Room & timer settings", systemImage: "slider.horizontal.3") }
                    .frame(minHeight: 44)
                    .accessibilityIdentifier("room-settings")
            }
            .frame(maxWidth: 620)
            .padding(.horizontal, 16).padding(.vertical, 12)
            .frame(maxWidth: .infinity)
        }
        .background(paper)
        .sheet(isPresented: $settings) { Settings(showPlus: $showPlus) }
        .onChange(of: studio.data.run?.id) { _ in endPrompt = false }
        .alert("End this session?", isPresented: $endPrompt) {
            Button("Keep focusing", role: .cancel) {}
            Button("End session", role: .destructive) { studio.end() }
        } message: { Text("An unfinished focus session won’t brew a cup.") }
        .sheet(item: Binding(get: { studio.data.reward }, set: { if $0 == nil { studio.collect(rest: false) } })) { cup in
            VStack(spacing: 18) {
                Image(cup.tea.rawValue).resizable().scaledToFit().frame(width: 160, height: 150).accessibilityHidden(true)
                Text("Your tea is ready!").font(.system(.largeTitle, design: .serif))
                Text(cup.tea.name)
                Label("\(leaves(cup.minutes)) earned", systemImage: "leaf")
                Button("Start a break") { studio.collect(rest: true) }.buttonStyle(.borderedProminent)
                Button("Collect cup") { studio.collect(rest: false) }
            }
            .padding(28).frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(paper)
        }
    }

    private var timerCard: some View {
        VStack(spacing: 12) {
            Picker("Session", selection: Binding(get: { studio.data.mode }, set: { next in studio.change { $0.mode = next } })) {
                ForEach(SessionMode.allCases) { Text($0.rawValue).tag($0) }
            }
            .pickerStyle(.segmented).disabled(studio.data.run != nil)
            TimelineView(.periodic(from: .now, by: 0.25)) { context in
                let seconds = studio.data.timer(at: context.date)
                Text(String(format: "%02d:%02d", seconds / 60, seconds % 60))
                    .font(.system(size: 68, weight: .regular, design: .serif))
                    .monospacedDigit().lineLimit(1).minimumScaleFactor(0.5)
                    .accessibilityLabel("\(seconds / 60) minutes, \(seconds % 60) seconds")
            }
            if studio.data.run == nil && !studio.data.openEnded {
                HStack {
                    ForEach(studio.data.mode == .focus ? [15, 25, 50] : [5, 10, 15], id: \.self) { minutes in
                        Button("\(minutes) min") {
                            studio.change {
                                if $0.mode == .focus { $0.focusMinutes = minutes } else { $0.breakMinutes = minutes }
                            }
                        }.buttonStyle(.bordered)
                            .tint(minutes == studio.data.minutes ? sage : .secondary)
                    }
                }
            }
            if studio.data.mode == .focus {
                Picker("Brew", selection: Binding(get: { studio.data.tea }, set: { tea in studio.change { $0.tea = tea } })) {
                    ForEach(Tea.allCases) { Text($0.name).tag($0) }
                }.disabled(studio.data.run != nil)
            }
            Button { studio.toggle() } label: {
                Label(actionTitle, systemImage: studio.data.run?.began != nil ? "pause.fill" : "play.fill")
                    .frame(maxWidth: .infinity, minHeight: 30)
            }.buttonStyle(.borderedProminent)
                .accessibilityIdentifier("timer-action")
            if let run = studio.data.run {
                Button(run.target == nil ? "Finish focus" : "End session") {
                    if run.mode == .rest || (run.target == nil && run.duration(at: Date()) >= 60) { studio.end() }
                    else { endPrompt = true }
                }.frame(minHeight: 42)
            }
        }
        .padding(16).background(.white, in: RoundedRectangle(cornerRadius: 22))
    }

    private var actionTitle: String {
        if let run = studio.data.run { return run.began == nil ? "Resume" : "Pause" }
        return studio.data.mode == .focus ? "Start focus" : "Start break"
    }
}

private struct RoomArt: View {
    let data: Studio
    let plus: Bool
    let greeting: Bool
    let pet: () -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 12, paused: reduceMotion)) { context in
            let phase = context.date.timeIntervalSinceReferenceDate
            GeometryReader { geometry in
                let width = geometry.size.width
                let height = geometry.size.height
                ZStack {
                    Image("studio").resizable().scaledToFill().frame(width: width, height: height)
                    if plus && data.light != .sun {
                        (data.light == .night ? Color.indigo.opacity(0.38) : Color.orange.opacity(0.22))
                            .allowsHitTesting(false)
                    }
                    if let tea = data.display {
                        Image(tea.rawValue).resizable().scaledToFit().frame(width: width * 0.15)
                            .position(x: width * 0.25, y: height * 0.84)
                    }
                    Button(action: pet) {
                        Image(sprite(phase: phase)).resizable().scaledToFit().frame(width: width * 0.33)
                            .scaleEffect(x: 1, y: reduceMotion ? 1 : 1 + sin(phase * 2) * 0.018, anchor: .bottom)
                    }.buttonStyle(.plain).accessibilityLabel("Say hello to Pomi")
                        .position(x: width * 0.58, y: height * 0.72)
                }
            }
        }
        .aspectRatio(1.55, contentMode: .fit).clipShape(RoundedRectangle(cornerRadius: 22))
        .accessibilityElement(children: .contain)
    }

    private func sprite(phase: TimeInterval) -> String {
        if greeting { return "wave" }
        if data.mode == .rest { return "nap" }
        if data.run != nil {
            return !reduceMotion && data.run?.began != nil && phase.truncatingRemainder(dividingBy: 3.5) > 1.3 ? "pour" : "ready"
        }
        return "pomi"
    }
}

private struct TeaShelf: View {
    @EnvironmentObject var studio: StudioStore
    @State private var selected: Tea?

    var body: some View {
        ScrollView {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 12)], spacing: 12) {
                ForEach(Tea.allCases) { tea in
                    Button { selected = tea } label: {
                        VStack(spacing: 8) {
                            Image(tea.rawValue).resizable().scaledToFit().frame(height: 94)
                            Text(tea.name).font(.headline)
                            Text("\(studio.data.brews.filter { $0.tea == tea }.count) brewed").font(.caption)
                        }.padding(10).frame(maxWidth: .infinity)
                            .background(.white, in: RoundedRectangle(cornerRadius: 16))
                    }.buttonStyle(.plain)
                }
            }.padding(16)
        }.background(paper)
            .sheet(item: $selected) { tea in
                VStack(spacing: 16) {
                    Image(tea.rawValue).resizable().scaledToFit().frame(height: 150)
                    Text(tea.name).font(.system(.title, design: .serif))
                    Button("Brew this tea") { studio.change { $0.tea = tea }; selected = nil }
                        .buttonStyle(.borderedProminent).disabled(studio.data.run != nil)
                    Button(studio.data.display == tea ? "Remove keepsake" : studio.data.owned.contains(tea) ? "Display keepsake" : "Display keepsake · 5 leaves") {
                        studio.change {
                            if $0.display == tea { $0.display = nil; return }
                            if !$0.owned.contains(tea) {
                                guard $0.leaves >= 5 else { return }
                                $0.leaves -= 5
                                $0.owned.insert(tea)
                            }
                            $0.display = tea
                        }
                        selected = nil
                    }.disabled(!studio.data.owned.contains(tea) && studio.data.leaves < 5)
                    Button("Done") { selected = nil }
                }.padding(24)
            }
    }
}

private struct Journal: View {
    @EnvironmentObject var studio: StudioStore
    var body: some View {
        List {
            Section("Today") {
                let entries = studio.data.brews.filter { Calendar.current.isDateInToday($0.ended) }
                Text("\(Int(entries.reduce(0) { $0 + $1.seconds } / 60)) min focused · \(cups(entries.count))")
            }
            Section("Past seven days") {
                ForEach((0..<7).reversed(), id: \.self) { offset in
                    if let date = Calendar.current.date(byAdding: .day, value: -offset, to: .now) {
                        let entries = studio.data.brews.filter { Calendar.current.isDate($0.ended, inSameDayAs: date) }
                        LabeledContent(date.formatted(.dateTime.weekday(.wide)), value: "\(Int(entries.reduce(0) { $0 + $1.seconds } / 60)) min")
                    }
                }
            }
            Section("Brew history") {
                if studio.data.brews.isEmpty { Text("Your finished focus sessions will appear here.") }
                ForEach(studio.data.brews) { brew in
                    HStack {
                        Image(brew.tea.rawValue).resizable().scaledToFit().frame(width: 45).accessibilityHidden(true)
                        VStack(alignment: .leading) {
                            Text(brew.tea.name)
                            Text(brew.ended.formatted(date: .abbreviated, time: .shortened)).font(.caption)
                        }
                        Spacer()
                        Text("\(brew.minutes) min").monospacedDigit()
                    }
                }
            }
        }.scrollContentBackground(.hidden).background(paper)
    }
}

private struct Settings: View {
    @EnvironmentObject var studio: StudioStore
    @EnvironmentObject var shop: PlusStore
    @Environment(\.dismiss) private var dismiss
    @Binding var showPlus: Bool

    var body: some View {
        NavigationStack {
            Form {
                Section("Timer") {
                    Stepper("Focus · \(studio.data.focusMinutes) min", value: Binding(get: { studio.data.focusMinutes }, set: { value in studio.change { $0.focusMinutes = value } }), in: 1...180)
                        .disabled(studio.data.run != nil)
                    Stepper("Break · \(studio.data.breakMinutes) min", value: Binding(get: { studio.data.breakMinutes }, set: { value in studio.change { $0.breakMinutes = value } }), in: 1...180)
                        .disabled(studio.data.run != nil)
                    Toggle("Count-up focus", isOn: Binding(get: { studio.data.countUp }, set: { value in studio.change { $0.countUp = value } }))
                        .disabled(studio.data.run != nil)
                    Toggle("Timer alerts", isOn: Binding(get: { studio.data.alerts }, set: { value in Task { await studio.setAlerts(value) } }))
                }
                Section("Room") {
                    ForEach(Light.allCases) { light in
                        Button {
                            if light != .sun && !shop.unlocked { openPlus() }
                            else { studio.change { $0.light = light } }
                        } label: {
                            LabeledContent(light.rawValue) {
                                if light != .sun && !shop.unlocked { Image(systemName: "lock") }
                                else if studio.data.light == light { Image(systemName: "checkmark") }
                            }
                        }
                    }
                    ForEach(Sound.allCases) { sound in
                        Button {
                            if (sound == .forest || sound == .hearth) && !shop.unlocked { openPlus() }
                            else { studio.change { $0.sound = sound } }
                        } label: {
                            LabeledContent(sound.label) {
                                if (sound == .forest || sound == .hearth) && !shop.unlocked { Image(systemName: "lock") }
                                else if studio.data.sound == sound { Image(systemName: "checkmark") }
                            }
                        }
                    }
                }
                Section { Button("Pomipaw Plus", action: openPlus); StoreLinks() }
            }
            .navigationTitle("Settings")
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
        }
    }

    private func openPlus() {
        dismiss()
        Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(450))
            showPlus = true
        }
    }
}

private struct Paywall: View {
    @EnvironmentObject var shop: PlusStore
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    Image("wave").resizable().scaledToFit().frame(height: 144).accessibilityHidden(true)
                    Text("Pomipaw Plus").font(.system(.largeTitle, design: .serif).bold())
                    Text("Unlock two room lighting themes and two extra soundscapes.")
                    if shop.unlocked { Label("Plus is active", systemImage: "checkmark.seal.fill") }
                    else {
                        Text("One-time purchase. No subscription.").font(.callout)
                        if let price = shop.price, !price.isEmpty {
                            Button("Unlock Plus · \(price)") { shop.buy() }.buttonStyle(.borderedProminent).disabled(shop.busy)
                        } else if !shop.busy {
                            Button("Retry loading price") { shop.load() }.buttonStyle(.bordered)
                        }
                    }
                    if shop.busy { ProgressView().accessibilityLabel("Contacting the store") }
                    if let message = shop.message { Text(message).font(.callout) }
                    Button("Restore purchases") { shop.restore() }.disabled(shop.busy)
                    StoreLinks()
                }.padding(24).frame(maxWidth: .infinity)
            }.background(paper)
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
                .task { shop.load() }
        }
    }
}

private struct StoreLinks: View {
    var body: some View {
        if let privacy = Bundle.main.object(forInfoDictionaryKey: "PrivacyPolicyURL") as? String,
           let url = URL(string: privacy), url.scheme == "https" {
            Link("Privacy policy", destination: url)
        }
        Link("Terms of use", destination: URL(string: "https://www.apple.com/legal/internet-services/itunes/dev/stdeula/")!)
    }
}
