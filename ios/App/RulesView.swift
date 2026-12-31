import SwiftUI

/// Rules of one app or, with Rules.all, of the whole list.
struct RulesView: View {
    private enum Ask: String, Identifiable { case window, limit; var id: String { rawValue } }

    @EnvironmentObject private var store: Store
    @Environment(\.dismiss) private var dismiss
    var id: String
    @State private var ask: Ask?
    @State private var confirming = false
    @State private var period = Period.day

    private var app: ListedApp? { store.saved.app(id) }
    private var rules: AppRules { id == Rules.all ? store.saved.general : app?.rules ?? AppRules() }

    var body: some View {
        TimelineView(.periodic(from: .now, by: 20)) { _ in content(store.time) }
            .navigationTitle(app?.name ?? T("all_apps"))
            .navigationBarTitleDisplayMode(.inline)
            .sheet(item: $ask) { ask in
                switch ask {
                case .window: WindowView(current: rules.schedule.last?.value, isNew: current(rules.schedule, store.time.day) == nil, save: setWindow)
                case .limit: LimitView(current: rules.limit.last?.value, save: setLimit)
                }
            }
            .alert(T("block_confirm_title", app?.name ?? ""), isPresented: $confirming) {
                Button(T("block"), role: .destructive) { store.update { saved, time in saved.change(id) { $0.block = Timer(Rules.day, time.now) } } }
                Button(T("back"), role: .cancel) {}
            } message: { Text(T("block_confirm_text", duration(Rules.day))) }
    }

    @ViewBuilder private func content(_ time: Moment) -> some View {
        let window = current(rules.schedule, time.day), limit = current(rules.limit, time.day)
        List {
            if let reason = store.saved.reason(id, time) {
                Text(T("blocked_for", duration(minutes: reason.minutes))).font(.headline).foregroundStyle(Color.danger)
            }
            if app != nil {
                Section { UsageSummary(app: id, period: $period, limit: limit) }
            }
            Section {
                Button { ask = .window } label: {
                    Line(title: T("blocked_hours"), detail: next(rules.schedule, time.day) { $0.map { T("tomorrow", text($0)) } ?? T("tomorrow_none") },
                         value: window.map(text) ?? T("none"))
                }
                if app != nil {
                    Button { ask = .limit } label: {
                        Line(title: T("daily_limit"), detail: next(rules.limit, time.day) { T("tomorrow", $0.map { duration(minutes: $0) } ?? T("no_limit")) },
                             value: limit.map { duration(minutes: $0) } ?? T("no_limit"))
                    }
                    included(time)
                    if KnownApp.of(id)?.video != nil { VideoToggle(id: id, time: time) }
                }
            } header: { Text(T("rules")) } footer: { if app == nil { Text(T("all_apps_note")) } }
            if app != nil {
                Section { NavigationLink(T("automation_steps")) { AutomationView(id: id) } }
                Section {
                    Button(T("remove_app"), role: .destructive) { store.update { $0.remove(id, $1) }; dismiss() }
                        .disabled(!store.saved.removable(id, time))
                } footer: { if !store.saved.removable(id, time) { Text(T("remove_app_note")) } }
            }
        }
        .safeAreaInset(edge: .bottom) {
            if app != nil, (rules.block?.left(time.now) ?? 0) == 0 {
                MainButton(title: T("block_day", duration(Rules.day))) { confirming = true }.padding().background(.bar)
            }
        }
    }

    /// What applies later, if it is different from now.
    private func next<V: Codable & Equatable>(_ versions: [Version<V>], _ day: Int, _ text: (V?) -> String) -> String? {
        guard let last = versions.last, last.from > day, last.value != current(versions, day) else { return nil }
        return text(last.value)
    }

    private func included(_ time: Moment) -> some View {
        let leaving = (rules.freeFrom ?? 0) > time.day
        return Toggle(isOn: Binding { rules.freeFrom == nil } set: { on in
            store.update { saved, time in
                let from = Schedule.startDay(saved.general.schedule, day: time.day, minute: time.minute)
                saved.change(id) { $0.freeFrom = on ? nil : from }
            }
        }) { Line(title: T("include_all"), detail: leaving ? T("leaving_tomorrow") : nil) }
        .tint(.brand)
    }

    private func setWindow(_ window: Window?) {
        store.update { saved, time in
            saved.change(id) { $0.schedule = Schedule.change($0.schedule, to: window, day: time.day, minute: time.minute) }
        }
    }

    private func setLimit(_ minutes: Int?) {
        store.update { saved, time in saved.change(id) { $0.limit = Limit.change($0.limit, to: minutes, day: time.day) } }
    }
}

private struct WindowView: View {
    @Environment(\.dismiss) private var dismiss
    var current: Window?
    var isNew: Bool
    var save: (Window?) -> Void
    @State private var start: Date
    @State private var end: Date

    init(current: Window?, isNew: Bool, save: @escaping (Window?) -> Void) {
        self.current = current
        self.isNew = isNew
        self.save = save
        _start = State(initialValue: Self.date(current?.start ?? 22 * 60))
        _end = State(initialValue: Self.date(current?.end ?? 6 * 60))
    }

    private static func date(_ minute: Int) -> Date { Calendar.current.date(bySettingHour: minute / 60, minute: minute % 60, second: 0, of: .now) ?? .now }

    private static func minute(_ date: Date) -> Int {
        let parts = Calendar.current.dateComponents([.hour, .minute], from: date)
        return (parts.hour ?? 0) * 60 + (parts.minute ?? 0)
    }

    var body: some View {
        let chosen = Window(start: Self.minute(start), end: Self.minute(end)), valid = chosen.start != chosen.end
        NavigationStack {
            Form {
                Section {
                    DatePicker(T("start"), selection: $start, displayedComponents: .hourAndMinute)
                    DatePicker(T("end"), selection: $end, displayedComponents: .hourAndMinute)
                } footer: { Text(T(!valid ? "window_invalid" : isNew ? "starts_now" : "starts_tomorrow")) }
                if current != nil { Button(T("remove"), role: .destructive) { save(nil); dismiss() } }
            }
            .navigationTitle(T("blocked_hours"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(T("back")) { dismiss() } }
                ToolbarItem(placement: .confirmationAction) { Button(T("save")) { save(chosen); dismiss() }.disabled(!valid) }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

private struct LimitView: View {
    @Environment(\.dismiss) private var dismiss
    var current: Int?
    var save: (Int?) -> Void

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach([1, 15, 30, 60, 120, nil], id: \.self) { option in
                        Choice(text: option.map { duration(minutes: $0) } ?? T("no_limit"), selected: option == current) { save(option); dismiss() }
                    }
                } footer: { Text(T("ios_limit_note")) }
            }
            .navigationTitle(T("daily_limit"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(T("back")) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
    }
}

struct Choice: View {
    var text: String
    var selected: Bool
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack {
                Text(text).foregroundStyle(Color.primary)
                Spacer()
                if selected { Image(systemName: "checkmark").foregroundStyle(Color.link) }
            }
        }
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}
