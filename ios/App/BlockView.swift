import SwiftUI
import WebKit

struct BlockView: View {
    @EnvironmentObject private var store: Store
    var id: String
    @State private var browsing = false

    var body: some View {
        TimelineView(.periodic(from: .now, by: 5)) { _ in
            let time = store.time, reason = store.saved.reason(id, time)
            VStack(spacing: 16) {
                ScrollView { message(reason).frame(maxWidth: .infinity).padding(.top, 120) }
                if let reason {
                    let left = store.saved.unlocksLeft(time.day)
                    // A short-video block has no unlock, so it would still be blocked after it
                    if left > 0, Store.hasPasscode, !store.saved.video(id, time.day) {
                        Button(T("unlock", duration(Rules.unlockTime))) { Task { await store.unlock(id) } }.frame(minHeight: 44)
                    }
                    if !reason.keys.isEmpty {
                        Text(unlocksText(left)).font(.footnote).foregroundStyle(.secondary)
                    }
                } else if KnownApp.of(id)?.video?.site != nil, store.saved.video(id, time.day) {
                    MainButton(title: T("open_site")) { browsing = true }
                }
                Button(T("see_rules")) { store.shown = nil }.frame(minHeight: 44)
            }
            .padding()
        }
        .fullScreenCover(isPresented: $browsing) {
            if let site = KnownApp.of(id)?.video?.site { SiteView(id: id, site: site).environmentObject(store).tint(.link) }
        }
    }

    private func message(_ reason: Reason?) -> some View {
        VStack(spacing: 8) {
            if let reason {
                Text(T("app_blocked", store.saved.app(id)?.name ?? "")).font(.title3).foregroundStyle(.secondary)
                Text(duration(minutes: reason.minutes)).font(.largeTitle.weight(.semibold))
                Text(T("remaining")).foregroundStyle(.secondary)
            } else if store.saved.video(id, store.time.day) {
                Text(T("video_blocked", T(KnownApp.of(id)?.video?.text ?? ""))).font(.title2.weight(.semibold))
                if KnownApp.of(id)?.video?.site != nil { Text(T("site_note")).foregroundStyle(.secondary) }
            } else {
                Text(T("status_none")).font(.title2.weight(.semibold))
            }
        }
        .multilineTextAlignment(.center)
    }
}

/// The network's own site, without its short videos. Counts as use of the app and respects its rules.
struct SiteView: View {
    @EnvironmentObject private var store: Store
    @Environment(\.dismiss) private var dismiss
    @Environment(\.scenePhase) private var phase
    var id: String
    var site: URL
    private let check = Foundation.Timer.publish(every: 5, on: .main, in: .common).autoconnect()

    var body: some View {
        NavigationStack {
            Web(site: site)
                .ignoresSafeArea(edges: .bottom)
                .navigationTitle(store.saved.app(id)?.name ?? "")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .cancellationAction) { Button(T("back")) { dismiss() } } }
        }
        .onAppear { count(true) }
        .onDisappear { count(false) }
        .onChange(of: phase) { if phase == .active { count(true) } else if phase == .background { count(false) } }
        .onReceive(check) { _ in if store.saved.reason(id, store.time) != nil { dismiss() } }
    }

    private func count(_ on: Bool) {
        store.update { saved, time in
            if on { saved.usage.opened(id, at: time.now.wall) } else { saved.usage.closed(id, at: time.now.wall) }
        }
    }
}

private struct Web: UIViewRepresentable {
    var site: URL

    func makeCoordinator() -> Guard { Guard() }
    func updateUIView(_ view: WKWebView, context: Context) {}

    func makeUIView(context: Context) -> WKWebView {
        let setup = WKWebViewConfiguration()
        setup.allowsInlineMediaPlayback = true
        // In its own world: the page cannot see or change it
        if let file = Bundle.main.url(forResource: "content", withExtension: "js"), let code = try? String(contentsOf: file, encoding: .utf8) {
            setup.userContentController.addUserScript(
                WKUserScript(source: code, injectionTime: .atDocumentStart, forMainFrameOnly: true, in: .defaultClient))
        }
        let view = WKWebView(frame: .zero, configuration: setup)
        view.navigationDelegate = context.coordinator
        view.uiDelegate = context.coordinator
        view.allowsBackForwardNavigationGestures = true
        view.load(URLRequest(url: site))
        return view
    }

    final class Guard: NSObject, WKNavigationDelegate, WKUIDelegate {
        /// Also refuses to leave for the app itself, which would be blocked.
        func webView(_ view: WKWebView, decidePolicyFor action: WKNavigationAction) async -> WKNavigationActionPolicy {
            guard let url = action.request.url else { return .cancel }
            let page = ["http", "https", "about", "blob", "data"].contains(url.scheme ?? "")
            return page && !ShortUrls.matches(url) ? .allow : .cancel
        }

        /// Links that ask for a new tab open in the same one.
        func webView(_ view: WKWebView, createWebViewWith configuration: WKWebViewConfiguration, for action: WKNavigationAction,
                     windowFeatures: WKWindowFeatures) -> WKWebView? {
            view.load(action.request)
            return nil
        }
    }
}
