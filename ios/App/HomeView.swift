import SwiftUI

struct HomeView: View {
    @EnvironmentObject private var store: Store
    @State private var query = ""
    @State private var adding = false
    @Environment(\.dynamicTypeSize) private var size

    var body: some View {
        NavigationStack {
            TimelineView(.periodic(from: .now, by: 20)) { _ in list(store.time) }
                .navigationTitle(title(store.time))
                .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: T("search_app"))
                .toolbar {
                    ToolbarItem(placement: .topBarTrailing) {
                        NavigationLink { SettingsView() } label: { Image(systemName: "gearshape") }
                            .accessibilityLabel(T("settings"))
                    }
                }
                .sheet(isPresented: $adding) { AddView() }
        }
    }

    private func title(_ time: Moment) -> String {
        let blocked = store.saved.apps.filter { store.saved.blocked($0.id, time) }.count
        return blocked > 0 ? T("apps_blocked", blocked) : T("status_none")
    }

    @ViewBuilder private func list(_ time: Moment) -> some View {
        let saved = store.saved
        let found = saved.apps.filter { query.isEmpty || $0.name.localizedStandardContains(query.trimmingCharacters(in: .whitespaces)) }
            .sorted { $0.name.localizedCompare($1.name) == .orderedAscending }
        List {
            if query.isEmpty { overview(time) }
            let ruled = found.filter { saved.blocked($0.id, time) || rule($0) != nil }
                .sorted { saved.blocked($0.id, time) && !saved.blocked($1.id, time) }
            let others = found.filter { app in !ruled.contains { $0.id == app.id } }
            if !ruled.isEmpty { Section(T("ruled_apps")) { ForEach(ruled) { line($0, time) } } }
            Section(others.isEmpty ? "" : T(ruled.isEmpty ? "apps" : "other_apps")) {
                ForEach(others) { line($0, time) }
                if query.isEmpty { Button { adding = true } label: { Label(T("add_app"), systemImage: "plus") } }
                else if found.isEmpty { Text(T("no_results", query)).foregroundStyle(.secondary) }
            }
        }
    }

    @ViewBuilder private func overview(_ time: Moment) -> some View {
        let saved = store.saved
        let waiting = saved.apps.filter { !$0.ready }
        Section {
            // The system cuts the large title at these sizes
            if size.isAccessibilitySize { Text(title(time)).font(.headline) }
            Line(title: T("ios_limits"), detail: T("ios_limits_note"), icon: "info.circle")
        }
        let ending = Signature.ending(store.expiry, now: time.now.wall)
        if ending || !waiting.isEmpty || !store.notices {
            Section(T("needs_setup")) {
                if ending { Line(title: T("expiry"), detail: store.expiryNote, icon: "clock.badge.exclamationmark", iconColor: .warn) }
                ForEach(waiting) { app in
                    NavigationLink { AutomationView(id: app.id) } label: {
                        Line(title: T("automation", app.name), detail: T("automation_note"), icon: "exclamationmark.circle", iconColor: .warn)
                    }
                }
                if !store.notices {
                    Button { Task { await store.askNotices() } } label: {
                        Line(title: T("notices"), detail: T("ios_notices_note"), icon: "bell", iconColor: .warn)
                    }
                }
            }
        }
        Section {
            NavigationLink { UsageView() } label: { UsageTile(time: time) }
        }
        Section {
            NavigationLink { RulesView(id: Rules.all) } label: {
                Line(title: T("all_apps"), detail: current(saved.general.schedule, time.day).map(text) ?? T("no_schedule"), icon: "iphone")
            }
            ForEach(saved.apps.filter { KnownApp.of($0.id)?.video != nil }) { VideoToggle(id: $0.id, time: time) }
        } header: { Text(T("blocks")) } footer: { Text(unlocksText(saved.unlocksLeft(time.day))) }
    }

    private func line(_ app: ListedApp, _ time: Moment) -> some View {
        let reason = store.saved.reason(app.id, time)
        return NavigationLink { RulesView(id: app.id) } label: {
            Line(title: app.name, detail: rule(app), value: reason.map { duration(minutes: $0.minutes) }, valueColor: .danger)
        }
    }

    private func rule(_ app: ListedApp) -> String? {
        let day = store.time.day
        let video = store.saved.video(app.id, day) ? KnownApp.of(app.id)?.video.map { T($0.text) } : nil
        let parts = [video, current(app.rules.schedule, day).map(text), current(app.rules.limit, day).map { T("per_day", duration(minutes: $0)) }]
        return parts.contains { $0 != nil } ? parts.compactMap { $0 }.joined(separator: " · ") : nil
    }
}

struct VideoToggle: View {
    @EnvironmentObject private var store: Store
    var id: String
    var time: Moment

    var body: some View {
        let until = store.saved.videos[id] ?? 0
        let ending = time.day < until && until != .max
        Toggle(isOn: Binding { until == .max } set: { on in store.update { $0.setVideo(id, on, $1.day) } }) {
            Line(title: T(KnownApp.of(id)?.video?.text ?? ""), detail: ending ? T("until_day_end") : nil, icon: "play.slash")
        }
        .tint(.brand)
    }
}

/// The day so far: the number and when the listed apps were used.
private struct UsageTile: View {
    @EnvironmentObject private var store: Store
    var time: Moment

    var body: some View {
        let usage = store.saved.usage, now = time.now.wall
        let average = usage.days(nil, 7, now: now, .current).average
        VStack(alignment: .leading, spacing: 4) {
            Text(T("screen_time")).font(.subheadline).foregroundStyle(.secondary)
            Text(spent(usage.time(nil, from: time.dayStart, to: now + 1, now: now))).font(.title2.weight(.semibold))
            Text([T("today"), average.map { "\(T("daily_average")): \(spent($0))" }].compactMap { $0 }.joined(separator: " · "))
                .font(.subheadline).foregroundStyle(.secondary)
            DayBars(hours: usage.hours(nil, dayStart: time.dayStart, now: now))
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }
}

private struct AddView: View {
    @EnvironmentObject private var store: Store
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""

    var body: some View {
        NavigationStack {
            List {
                Section {
                    TextField(T("app_name"), text: $name).submitLabel(.done).onSubmit(addTyped)
                    if !typed.isEmpty { Button(T("add_named", typed), action: addTyped) }
                }
                Section {
                    ForEach(KnownApp.all.filter { store.saved.app($0.id) == nil }, id: \.id) { app in
                        Button { add(app.id, app.name) } label: { Line(title: app.name) }
                    }
                }
            }
            .navigationTitle(T("add_app"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(T("back")) { dismiss() } } }
        }
    }

    private var typed: String { name.trimmingCharacters(in: .whitespacesAndNewlines) }

    /// The name gives the id, so adding it again finds the same automation.
    private func addTyped() {
        let id = typed.lowercased()
        if !id.isEmpty, id != Rules.all { add(KnownApp.of(id)?.id ?? id, KnownApp.of(id)?.name ?? typed) }
    }

    private func add(_ id: String, _ name: String) {
        store.update { saved, _ in saved.add(id, name) }
        dismiss()
    }
}
