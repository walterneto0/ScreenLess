import SwiftUI

@main
struct ScreenLessApp: App {
    @ObservedObject private var store = Store.shared
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            HomeView()
                .environmentObject(store)
                .tint(.link)
                .preferredColorScheme(store.dark ? .dark : nil)
                .fullScreenCover(item: $store.shown) { BlockView(id: $0.id).environmentObject(store).tint(.link) }
                .onChange(of: phase) { if phase == .active { store.refresh() } }
        }
    }
}
