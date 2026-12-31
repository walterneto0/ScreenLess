import SwiftUI

/// How to connect one app: Apple only lets the user create automations.
struct AutomationView: View {
    @EnvironmentObject private var store: Store
    var id: String

    var body: some View {
        let name = store.saved.app(id)?.name ?? id
        List {
            if store.saved.app(id)?.ready == true {
                Label(T("automation_ready"), systemImage: "checkmark.circle").foregroundStyle(Color.link)
            }
            Section {
                Step(number: 1, text: T("step_new"))
                Step(number: 2, text: T("step_open", name))
                Step(number: 3, text: T("step_opened", T("intent_opened"), name))
                Step(number: 4, text: T("step_if", T("intent_show")))
                Step(number: 5, text: T("step_closed", T("intent_closed"), name))
                Step(number: 6, text: T("step_test", name))
            }
            Section { Link(T("open_shortcuts"), destination: URL(string: "shortcuts://")!) }
        }
        .navigationTitle(T("automation", name))
        .navigationBarTitleDisplayMode(.inline)
    }
}

/// Uses iOS's own lock on deleting apps, with a Screen Time code that only ScreenLess knows.
struct BarrierView: View {
    @EnvironmentObject private var store: Store
    @State private var locked = Code.read() != nil
    @State private var removing = false

    var body: some View {
        TimelineView(.periodic(from: .now, by: 20)) { _ in
            List { if locked { kept(Rules.exit(store.saved.exit, store.time.now)) } else { guide } }
        }
        .navigationTitle(T("barrier"))
        .navigationBarTitleDisplayMode(.inline)
        .onAppear { if !locked, store.saved.newCode == nil { store.update { saved, _ in saved.newCode = Code.random() } } }
        .alert(T("barrier_remove"), isPresented: $removing) {
            Button(T("remove"), role: .destructive) {
                Code.delete()
                store.update { saved, _ in saved.exit = nil; saved.newCode = Code.random() }
                locked = false
            }
            Button(T("back"), role: .cancel) {}
        } message: { Text(T("barrier_remove_note")) }
    }

    @ViewBuilder private var guide: some View {
        Section {
            Step(number: 1, text: T("barrier_code"))
            CodeText(code: store.saved.newCode ?? "")
            Step(number: 2, text: T("barrier_recovery"))
            Step(number: 3, text: T("barrier_delete"))
        } footer: { Text(T("barrier_note", duration(Rules.day))) }
        Section {
            Button(T("barrier_done")) {
                // Only forgets the visible copy after the Keychain has it
                if let code = store.saved.newCode, Code.save(code) {
                    store.update { saved, _ in saved.newCode = nil }
                    locked = true
                }
            }
        }
    }

    @ViewBuilder private func kept(_ phase: ExitPhase) -> some View {
        switch phase {
        case .none:
            Section {
                Button(T("barrier_ask")) {
                    Task {
                        if Store.hasPasscode, !(await store.confirm(T("barrier_ask"))) { return }
                        store.update { saved, time in
                            if Rules.exit(saved.exit, time.now) == .none { saved.exit = Timer(Rules.day, time.now) }
                        }
                    }
                }
            } footer: { Text(T("uninstall_ask_note", duration(Rules.day))) }
        case .waiting(let left):
            Section {
                Line(title: T("uninstall_waiting", duration(left)), detail: T("barrier_window", duration(Rules.exitWindow)), icon: "clock")
                cancel
            }
        case .open(let left):
            Section {
                CodeText(code: Code.read() ?? "")
                Line(title: T("time_left", duration(left)), icon: "clock")
                cancel
                Button(T("barrier_remove"), role: .destructive) { removing = true }
            }
        }
    }

    private var cancel: some View { Button(T("uninstall_cancel")) { store.update { saved, _ in saved.exit = nil } } }
}

private struct CodeText: View {
    var code: String
    var body: some View {
        Text(code).font(.title.monospacedDigit().weight(.semibold)).frame(maxWidth: .infinity)
            .alignmentGuide(.listRowSeparatorLeading) { _ in 0 }
            .accessibilityLabel(code.map(String.init).joined(separator: " "))
    }
}

/// The Screen Time code in the Keychain, which survives reinstalling the app.
enum Code {
    private static let item: [CFString: Any] = [kSecClass: kSecClassGenericPassword, kSecAttrService: "screen-time-code"]

    static func random() -> String { (0..<4).map { _ in String(Int.random(in: 0...9)) }.joined() }

    static func read() -> String? {
        var result: CFTypeRef?
        let status = SecItemCopyMatching(item.merging([kSecReturnData: true]) { $1 } as CFDictionary, &result)
        return status == errSecSuccess ? (result as? Data).flatMap { String(data: $0, encoding: .utf8) } : nil
    }

    static func save(_ code: String) -> Bool {
        let new = item.merging([kSecValueData: Data(code.utf8), kSecAttrAccessible: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly]) { $1 }
        return SecItemAdd(new as CFDictionary, nil) == errSecSuccess
    }

    static func delete() { SecItemDelete(item as CFDictionary) }
}
