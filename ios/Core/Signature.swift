import Foundation

/// Apps signed with a free Apple account stop opening after 7 days. The end date comes inside the app.
enum Signature {
    static let warning: Double = 24 * 3600

    /// profile: embedded.mobileprovision, a signed file with a property list in the middle.
    static func expiry(_ profile: Data) -> Date? {
        guard let start = profile.range(of: Data("<?xml".utf8)),
              let end = profile.range(of: Data("</plist>".utf8), in: start.lowerBound..<profile.endIndex) else { return nil }
        let list = try? PropertyListSerialization.propertyList(from: profile.subdata(in: start.lowerBound..<end.upperBound), format: nil)
        return (list as? [String: Any])?["ExpirationDate"] as? Date
    }

    static func ending(_ expiry: Date?, now: Double) -> Bool {
        expiry.map { $0.timeIntervalSince1970 - now <= warning } ?? false
    }
}
