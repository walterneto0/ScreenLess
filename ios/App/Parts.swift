import SwiftUI

/// Brand colors, as in Android's Theme.kt. Green only for what is on or the main action, orange for what is
/// missing, crimson for blocking and removal.
extension Color {
    static let brand = Color(hex: 0x0EC926)
    static let ink = Color(hex: 0x111411)
    static let link = Color(light: 0x2F7438, dark: 0x0EC926)
    static let warn = Color(light: 0xC9360E, dark: 0xFF8A65)
    static let danger = Color(light: 0xC90E40, dark: 0xFF8FA3)

    init(hex: Int) { self.init(light: hex, dark: hex) }

    init(light: Int, dark: Int) {
        self.init(uiColor: UIColor {
            let hex = $0.userInterfaceStyle == .dark ? dark : light
            return UIColor(red: CGFloat(hex >> 16) / 255, green: CGFloat(hex >> 8 & 255) / 255, blue: CGFloat(hex & 255) / 255, alpha: 1)
        })
    }
}

/// Text in the phone's language. The keys are the ones of Android's strings.xml, plus Tools/strings.json.
func T(_ key: String, _ args: CVarArg...) -> String {
    let format = NSLocalizedString(key, comment: "")
    return args.isEmpty ? format : String(format: format, locale: .current, arguments: args)
}

/// 12000 -> "3 h 20 min". Rounds up: never shows 0 min while a block is running.
func duration(_ seconds: Double) -> String { duration(minutes: Int((seconds / 60).rounded(.up))) }

/// Time already used: rounds down.
func spent(_ seconds: Double) -> String { duration(minutes: Int(seconds / 60)) }

func duration(minutes: Int) -> String {
    if minutes < 60 { return T("minutes", minutes) }
    return minutes % 60 == 0 ? T("hours", minutes / 60) : T("hours_minutes", minutes / 60, minutes % 60)
}

func clock(_ minute: Int) -> String { String(format: "%02d:%02d", locale: .current, minute / 60, minute % 60) }
func text(_ window: Window) -> String { T("window_range", clock(window.start), clock(window.end)) }
func percent(_ value: Double) -> String { value.formatted(.percent.precision(.fractionLength(0))) }

/// Title, detail below and value at the end; at large text sizes the value goes below.
struct Line: View {
    @Environment(\.dynamicTypeSize) private var size
    var title: String
    var detail: String?
    var value: String?
    var icon: String?
    var iconColor = Color.secondary
    var valueColor = Color.secondary

    var body: some View {
        Group {
            // The icon gives its room to the text
            if size.isAccessibilitySize {
                VStack(alignment: .leading, spacing: 4) { names; number }.frame(maxWidth: .infinity, alignment: .leading)
            } else {
                HStack(spacing: 12) {
                    if let icon { Image(systemName: icon).foregroundStyle(iconColor).frame(minWidth: 28).accessibilityHidden(true) }
                    names.frame(maxWidth: .infinity, alignment: .leading)
                    number.fixedSize()
                }
            }
        }
        .frame(minHeight: 32)
        .accessibilityElement(children: .combine)
    }

    private var names: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).foregroundStyle(Color.primary)
            if let detail { Text(detail).font(.subheadline).foregroundStyle(Color.secondary) }
        }
        .multilineTextAlignment(.leading)
    }

    @ViewBuilder private var number: some View {
        if let value { Text(value).font(.subheadline).foregroundStyle(valueColor) }
    }
}

struct MainButton: View {
    var title: String
    var action: () -> Void

    var body: some View {
        Button(action: action) { Text(title).fontWeight(.semibold).foregroundStyle(Color.ink).frame(maxWidth: .infinity, minHeight: 32) }
            .buttonStyle(.borderedProminent)
            .tint(.brand)
    }
}

/// A numbered instruction.
struct Step: View {
    var number: Int
    var text: String

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 12) {
            Text(number, format: .number).font(.headline).foregroundStyle(.secondary).frame(minWidth: 20)
            Text(text)
        }
        .accessibilityElement(children: .combine)
    }
}

func unlocksText(_ left: Int) -> String { left == 0 ? T("unlocks_none") : T("unlocks_left", left) }
