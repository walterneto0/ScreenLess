import Foundation

/// Short-video addresses. The rest of each site stays available. Safari/rules.js has the same list.
enum ShortUrls {
    private static let wholeSite = ["tiktok.com", "kwai.com", "kwai-video.com", "kw.ai"]
    private static let paths = [
        "youtube.com": "^/shorts(/.*)?$",
        "instagram.com": "^/(reels?(/.*)?|[^/]+/reel/.+)$",
        "facebook.com": "^/(reels?(/.*)?|share/r/.+|[^/]+/reels?/.+)$",
        "snapchat.com": "^/(@[^/]+/)?spotlight(/.*)?$",
    ]

    static func matches(_ url: URL) -> Bool {
        guard let host = url.host?.lowercased() else { return false }
        func belongs(_ site: String) -> Bool { host == site || host.hasSuffix("." + site) }
        if wholeSite.contains(where: belongs) { return true }
        let path = url.path.lowercased()
        return paths.contains { belongs($0.key) && path.range(of: $0.value, options: .regularExpression) != nil }
    }
}
