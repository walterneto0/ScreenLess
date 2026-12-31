import Foundation

/// Safari requires it; the extension only uses content.js and never talks to the app.
final class Handler: NSObject, NSExtensionRequestHandling {
    func beginRequest(with context: NSExtensionContext) { context.completeRequest(returningItems: nil) }
}
