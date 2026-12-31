import AppIntents

/// An app of the list, as Shortcuts sees it.
struct TargetApp: AppEntity {
    static let typeDisplayRepresentation: TypeDisplayRepresentation = "intent_app"
    static let defaultQuery = TargetQuery()
    let id: String
    let name: String
    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)") }
}

struct TargetQuery: EntityQuery {
    /// Also answers for apps out of the list: the automation must go on in silence.
    @MainActor
    func entities(for identifiers: [String]) async throws -> [TargetApp] {
        identifiers.map { TargetApp(id: $0, name: Store.shared.saved.app($0)?.name ?? KnownApp.of($0)?.name ?? $0) }
    }

    @MainActor
    func suggestedEntities() async throws -> [TargetApp] {
        Store.shared.saved.apps.map { TargetApp(id: $0.id, name: $0.name) }
    }
}

struct AppOpened: AppIntent {
    static let title: LocalizedStringResource = "intent_opened"
    static let description = IntentDescription("intent_opened_note")
    @Parameter(title: "intent_app") var app: TargetApp

    @MainActor
    func perform() async throws -> some IntentResult & ReturnsValue<Bool> { .result(value: Store.shared.opened(app.id)) }
}

struct AppClosed: AppIntent {
    static let title: LocalizedStringResource = "intent_closed"
    static let description = IntentDescription("intent_closed_note")
    @Parameter(title: "intent_app") var app: TargetApp

    @MainActor
    func perform() async throws -> some IntentResult {
        Store.shared.closed(app.id)
        return .result()
    }
}

struct ShowBlock: AppIntent {
    static let title: LocalizedStringResource = "intent_show"
    static let description = IntentDescription("intent_show_note")
    static let openAppWhenRun = true

    @MainActor
    func perform() async throws -> some IntentResult {
        Store.shared.showLast()
        return .result()
    }
}
