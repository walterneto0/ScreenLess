import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var store: Store

    var body: some View {
        List {
            Section(T("channel_protection")) {
                NavigationLink { BarrierView() } label: { Line(title: T("barrier"), icon: "lock") }
                Button { store.openSettings() } label: { Line(title: T("safari_videos"), detail: T("safari_note"), icon: "safari") }
            }
            Section {
                Button { store.openSettings() } label: {
                    Line(title: T("language"), detail: Locale.current.localizedString(forLanguageCode: Bundle.main.preferredLocalizations.first ?? "en"), icon: "globe")
                }
            }
            Section {
                Line(title: T("ios_limits"), detail: T("ios_limits_note"), icon: "info.circle")
                if let expiry = store.expiry {
                    Line(title: T("expiry_date"), value: expiry.formatted(date: .abbreviated, time: .omitted), icon: "clock")
                }
            } footer: { Text(T("version", Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "")) }
        }
        .navigationTitle(T("settings"))
        .navigationBarTitleDisplayMode(.inline)
    }
}
