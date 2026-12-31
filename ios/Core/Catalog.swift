import Foundation

/// Short videos of an app. text: key of its name; site is what remains usable; without it, the whole app is blocked.
struct ShortVideo: Equatable { var text: String; var site: URL? }

/// Apps offered by name, because iOS does not tell which ones are installed. Any other can be typed.
struct KnownApp: Equatable {
    var id: String
    var name: String
    /// Opens the app again after an unlock.
    var scheme: String?
    var video: ShortVideo?

    static let all = [
        KnownApp(id: "instagram", name: "Instagram", scheme: "instagram", video: ShortVideo(text: "instagram_reels", site: URL(string: "https://www.instagram.com/"))),
        KnownApp(id: "youtube", name: "YouTube", scheme: "youtube", video: ShortVideo(text: "youtube_shorts", site: URL(string: "https://m.youtube.com/"))),
        KnownApp(id: "tiktok", name: "TikTok", scheme: "tiktok", video: ShortVideo(text: "tiktok", site: nil)),
        KnownApp(id: "kwai", name: "Kwai", scheme: "kwai", video: ShortVideo(text: "kwai", site: nil)),
        KnownApp(id: "facebook", name: "Facebook", scheme: "fb"), KnownApp(id: "x", name: "X", scheme: "twitter"),
        KnownApp(id: "threads", name: "Threads", scheme: "barcelona"), KnownApp(id: "whatsapp", name: "WhatsApp", scheme: "whatsapp"),
        KnownApp(id: "telegram", name: "Telegram", scheme: "tg"), KnownApp(id: "discord", name: "Discord", scheme: "discord"),
        KnownApp(id: "snapchat", name: "Snapchat", scheme: "snapchat"), KnownApp(id: "reddit", name: "Reddit", scheme: "reddit"),
        KnownApp(id: "pinterest", name: "Pinterest", scheme: "pinterest"), KnownApp(id: "netflix", name: "Netflix", scheme: "nflx"),
        KnownApp(id: "twitch", name: "Twitch", scheme: "twitch"), KnownApp(id: "safari", name: "Safari"),
        KnownApp(id: "chrome", name: "Chrome", scheme: "googlechrome"),
    ]

    static func of(_ id: String) -> KnownApp? { all.first { $0.id == id } }
}
