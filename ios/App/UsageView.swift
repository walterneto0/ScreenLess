import Charts
import SwiftUI

enum Period: String, CaseIterable, Identifiable {
    case day, week, month
    var id: String { rawValue }
    var days: Int { self == .day ? 1 : self == .week ? 7 : 30 }
}

/// Numbers taken from the sources below; docs/specs/usage.md says where each one comes from.
private enum Research {
    static let students = 58, limit = 120, before = 285, during = 129
    static let depression = 0.27, insomnia = 0.18, stress = 0.16
    static let problematic = 0.23, reviewed = 41, adults = 10_000, awake = 16
    static let sources = [
        ("Pieh et al., BMC Medicine, 2025", "https://doi.org/10.1186/s12916-025-03944-z"),
        ("Sohn et al., BMC Psychiatry, 2019", "https://doi.org/10.1186/s12888-019-2350-x"),
        ("Winbush et al., PNAS, 2025", "https://doi.org/10.1073/pnas.2427311122"),
    ]
}

struct UsageView: View {
    @State private var comparing = false

    var body: some View {
        List {
            Picker("", selection: $comparing) {
                Text(T("your_use")).tag(false)
                Text(T("comparison")).tag(true)
            }
            .pickerStyle(.segmented).labelsHidden().listRowBackground(Color.clear).listRowInsets(EdgeInsets())
            if comparing { Comparison() } else { YourUse() }
        }
        .navigationTitle(T("screen_time"))
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct YourUse: View {
    @EnvironmentObject private var store: Store
    @State private var period = Period.day
    @State private var asking = false

    var body: some View {
        let saved = store.saved, now = store.time.now.wall
        let used = saved.apps.map { ($0, total(saved.usage, $0.id, period, now)) }.filter { $0.1 >= 60 }.sorted { $0.1 > $1.1 }
        Section { UsageSummary(app: nil, period: $period, limit: nil) } footer: { Text(T("usage_listed")) }
        Section(T("weekly_goal")) { goal(saved, now) }
        if !used.isEmpty {
            Section(T("apps")) {
                ForEach(used, id: \.0.id) { app, time in
                    NavigationLink { RulesView(id: app.id) } label: { Line(title: app.name, value: spent(time)) }
                }
            }
        }
    }

    @ViewBuilder private func goal(_ saved: Saved, _ now: Double) -> some View {
        let days = saved.usage.days(nil, 7, now: now, .current)
        let baseline = saved.goal?.baseline ?? days.average ?? 0
        if let goal = saved.goal {
            let used = goal.used(saved.usage, now: now, .current)
            Button { asking = true } label: {
                VStack(alignment: .leading, spacing: 8) {
                    Text(T("goal_progress", spent(used), spent(goal.weekly))).foregroundStyle(Color.primary)
                    ProgressView(value: min(used, goal.weekly), total: max(goal.weekly, 1))
                }
            }
            .sheet(isPresented: $asking) { GoalView(baseline: baseline) }
        } else if days.filter(\.full).count < Goal.daysNeeded || baseline < 60 {
            Line(title: T("goal_none"), detail: T("goal_wait", Goal.daysNeeded))
        } else {
            Button { asking = true } label: { Line(title: T("goal_none"), detail: T("goal_pick")) }
                .sheet(isPresented: $asking) { GoalView(baseline: baseline) }
        }
    }
}

private struct GoalView: View {
    @EnvironmentObject private var store: Store
    @Environment(\.dismiss) private var dismiss
    var baseline: Double

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(Goal.options, id: \.self) { option in
                        Choice(text: T("goal_option", percent(Double(option) / 100), spent(Goal.target(baseline, option))),
                               selected: store.saved.goal?.percent == option) { set(option) }
                    }
                    Choice(text: T("goal_none"), selected: store.saved.goal == nil) { set(nil) }
                } footer: { Text(T("goal_note", spent(baseline))) }
            }
            .navigationTitle(T("weekly_goal"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(T("back")) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
    }

    /// Changing the percentage keeps the baseline, so the goal does not tighten by itself.
    private func set(_ option: Int?) {
        store.update { saved, time in
            let start = saved.goal?.start ?? Date(timeIntervalSince1970: time.dayStart)
            saved.goal = option.map { Goal(percent: $0, baseline: baseline, start: start) }
        }
        dismiss()
    }
}

private func total(_ usage: Usage, _ app: String?, _ period: Period, _ now: Double) -> Double {
    let days = usage.days(app, period.days, now: now, .current)
    return period == .day ? days.last?.seconds ?? 0 : days.average ?? 0
}

/// Time used in a period: number, chart and openings. app nil: every listed app.
struct UsageSummary: View {
    @EnvironmentObject private var store: Store
    var app: String?
    @Binding var period: Period
    var limit: Int?
    @State private var chosen: Date?

    private struct Bar: Identifiable { var id: Date; var seconds: Double }

    var body: some View {
        let usage = store.saved.usage, time = store.time, now = time.now.wall
        let bars = bars(usage, time)
        let picked = chosen.flatMap { date in bars.last { $0.id <= date } }
        VStack(alignment: .leading, spacing: 4) {
            Picker("", selection: $period) { ForEach(Period.allCases) { Text(T($0.rawValue)).tag($0) } }
                .pickerStyle(.segmented).labelsHidden().padding(.bottom, 12)
            // Without a full day there is no average yet, so it shows today
            let average = period == .day ? nil : usage.days(app, period.days, now: now, .current).average
            Text(spent(picked?.seconds ?? average ?? total(usage, app, .day, now))).font(.title.weight(.semibold))
            Text(picked.map(name) ?? T(average == nil ? "today" : "daily_average")).font(.subheadline).foregroundStyle(.secondary)
            chart(bars, picked?.id)
            if let limit, period != .day {
                Text("\(T("daily_limit")): \(duration(minutes: limit))").font(.subheadline).foregroundStyle(.secondary)
            }
            if let app {
                let from = bars.first?.id.timeIntervalSince1970 ?? 0
                Text(T("opens", usage.openings(app, from: from, to: now + 1))).font(.subheadline).foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 8)
        .onChange(of: period) { chosen = nil }
    }

    private func bars(_ usage: Usage, _ time: Moment) -> [Bar] {
        if period == .day {
            return usage.hours(app, dayStart: time.dayStart, now: time.now.wall).enumerated()
                .map { Bar(id: Date(timeIntervalSince1970: time.dayStart + Double($0.offset) * 3600), seconds: $0.element) }
        }
        return usage.days(app, period.days, now: time.now.wall, .current).map { Bar(id: $0.start, seconds: $0.seconds) }
    }

    private func name(_ bar: Bar) -> String {
        period == .day ? bar.id.formatted(date: .omitted, time: .shortened) : bar.id.formatted(.dateTime.weekday().day().month())
    }

    private func chart(_ bars: [Bar], _ picked: Date?) -> some View {
        let most = max(bars.map(\.seconds).max() ?? 0, period == .day ? 0 : Double((limit ?? 0) * 60))
        // Round steps, so the axis never shows broken minutes
        let top = [600, 1200, 1800, 3600, 7200, 14400, 21600, 28800, 43200].first { most <= $0 } ?? 86400.0
        return Chart {
            ForEach(bars) { bar in
                BarMark(x: .value("", bar.id, unit: period == .day ? .hour : .day), y: .value("", bar.seconds), width: .ratio(0.7))
                    .foregroundStyle(Color.link.opacity(picked == nil || picked == bar.id ? 1 : 0.4))
                    .cornerRadius(3)
                    .accessibilityLabel(name(bar))
                    .accessibilityValue(spent(bar.seconds))
            }
            if let limit, period != .day {
                RuleMark(y: .value("", limit * 60)).lineStyle(StrokeStyle(lineWidth: 1.5, dash: [6, 3])).foregroundStyle(Color.primary)
            }
        }
        .chartYScale(domain: 0...top)
        .chartYAxis {
            AxisMarks(values: [0, top / 2, top]) { mark in
                AxisGridLine()
                AxisValueLabel { if let value = mark.as(Double.self), value > 0 { Text(spent(value)) } }
            }
        }
        .chartXAxis {
            AxisMarks(values: .stride(by: period == .day ? .hour : .day, count: period == .day ? 6 : period == .week ? 1 : 7)) { _ in
                AxisValueLabel(format: period == .day ? .dateTime.hour() : period == .week ? .dateTime.weekday(.narrow) : .dateTime.day(),
                               centered: period != .day)
            }
        }
        .chartXSelection(value: $chosen)
        // Larger, the labels cover each other; the number above grows with the text
        .dynamicTypeSize(...DynamicTypeSize.xxLarge)
        .frame(height: 150)
        .padding(.top, 12)
    }
}

/// The 24 hours at a glance, without values: a thin track marks the hours without use.
struct DayBars: View {
    var hours: [Double]

    var body: some View {
        let top = max(hours.max() ?? 0, 600)
        HStack(alignment: .bottom, spacing: 2) {
            ForEach(hours.indices, id: \.self) { hour in
                UnevenRoundedRectangle(topLeadingRadius: 2, topTrailingRadius: 2)
                    .fill(hours[hour] < 60 ? Color(.separator) : Color.link)
                    .frame(height: hours[hour] < 60 ? 2 : max(4, 40 * hours[hour] / top))
            }
        }
        .frame(height: 40, alignment: .bottom)
        .padding(.top, 8)
        .accessibilityHidden(true)
    }
}

/// iOS does not tell apps the total time, so the user types the average shown in Settings.
private struct Comparison: View {
    @EnvironmentObject private var store: Store
    @State private var asking = false

    var body: some View {
        Section {
            Button { asking = true } label: {
                Line(title: T("daily_average"), detail: T("average_note"), value: store.saved.average.map { duration(minutes: $0) } ?? T("average_set"),
                     valueColor: .link)
            }
            .sheet(isPresented: $asking) { AverageView(minutes: store.saved.average ?? 240) }
            if let average = store.saved.average {
                let most = max(average, Research.before)
                VStack(alignment: .leading, spacing: 16) {
                    Meter(name: T("you"), minutes: average, most: most, color: .link)
                    Meter(name: T("study_before"), minutes: Research.before, most: most, color: Color(.systemGray))
                    Meter(name: T("study_during"), minutes: Research.during, most: most, color: Color(.systemGray))
                }
                .padding(.vertical, 8)
            }
        } footer: {
            Text(T("study_text", Research.students, duration(minutes: Research.limit), percent(Research.depression), percent(Research.insomnia),
                   percent(Research.stress)))
        }
        if let average = store.saved.average {
            Section(T("pace")) {
                Line(title: T("pace_month"), value: duration(minutes: average * 30 / 60 * 60))
                Line(title: T("pace_year"), detail: T("pace_year_note", duration(minutes: Research.awake * 60)), value: T("days", average * 365 / (Research.awake * 60)))
            }
        }
        Section {
            ForEach(["sign_anxiety", "sign_control", "sign_neglect", "sign_more", "sign_harm"], id: \.self) { Text(T($0)) }
        } header: { Text(T("signs")) } footer: { Text(T("signs_note", percent(Research.problematic), Research.reviewed)) }
        Section(T("caution")) { Text(T("caution_text", Research.adults.formatted())).foregroundStyle(.secondary) }
        Section(T("sources")) { ForEach(Research.sources, id: \.0) { Link($0.0, destination: URL(string: $0.1)!) } }
    }
}

private struct AverageView: View {
    @EnvironmentObject private var store: Store
    @Environment(\.dismiss) private var dismiss
    @State var minutes: Int

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Picker(T("daily_average"), selection: $minutes) {
                        ForEach(Array(stride(from: 15, through: 960, by: 15)), id: \.self) { Text(duration(minutes: $0)) }
                    }
                    .pickerStyle(.wheel)
                } footer: { Text(T("average_note")) }
            }
            .navigationTitle(T("daily_average"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(T("back")) { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(T("save")) { store.update { saved, _ in saved.average = minutes }; dismiss() }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

private struct Meter: View {
    var name: String
    var minutes: Int
    var most: Int
    var color: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("\(name) · \(duration(minutes: minutes))").font(.subheadline)
            GeometryReader { space in
                UnevenRoundedRectangle(bottomTrailingRadius: 4, topTrailingRadius: 4).fill(color)
                    .frame(width: max(2, space.size.width * Double(minutes) / Double(most)))
            }
            .frame(height: 12)
        }
        .accessibilityElement(children: .combine)
    }
}
