import XCTest

/// Opens each screen with made-up data and keeps a picture of it.
@MainActor
final class ScreensTest: XCTestCase {
    private func open(_ arguments: [String] = [], dark: Bool = false) -> XCUIApplication {
        continueAfterFailure = false
        XCUIDevice.shared.appearance = dark ? .dark : .light
        let app = XCUIApplication()
        app.launchArguments = ["-demo"] + arguments
        app.launch()
        return app
    }

    private func keep(_ name: String, _ app: XCUIApplication) {
        let picture = XCTAttachment(screenshot: app.screenshot())
        picture.name = name
        picture.lifetime = .keepAlways
        add(picture)
    }

    private func tap(_ text: String, _ app: XCUIApplication) {
        let row = app.buttons.containing(NSPredicate(format: "label CONTAINS %@", text)).firstMatch
        for _ in 0..<6 where !(row.exists && row.isHittable) { app.swipeUp() }
        row.tap()
    }

    func testHomeAndUsage() {
        let app = open()
        XCTAssertTrue(app.staticTexts["Limited on iPhone"].firstMatch.waitForExistence(timeout: 20)
            || app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS 'Limited on iPhone'")).firstMatch.exists)
        keep("home", app)
        tap("Screen time", app)
        keep("usage-day", app)
        app.buttons["Week"].tap()
        keep("usage-week", app)
        app.buttons["Comparison"].tap()
        keep("comparison", app)
    }

    func testRulesAndAutomation() {
        let app = open()
        tap("YouTube, ", app)
        app.buttons["Week"].tap()
        keep("rules", app)
        app.swipeUp()
        keep("rules-end", app)
        tap("How to create the automation", app)
        keep("automation", app)
    }

    func testBarrierAndSettings() {
        let app = open()
        app.buttons["Settings"].tap()
        keep("settings", app)
        tap("Prevent deleting apps", app)
        keep("barrier", app)
    }

    func testBlocks() {
        keep("block-time", open(["-block", "tiktok"]))
        let app = open(["-block", "instagram"], dark: true)
        XCTAssertTrue(app.buttons["Open the site without short videos"].waitForExistence(timeout: 20))
        keep("block-video-dark", app)
    }

    func testLooks() {
        keep("home-dark", open(dark: true))
        keep("home-arabic", open(["-AppleLanguages", "(ar)", "-AppleLocale", "ar_EG"]))
        keep("home-portuguese", open(["-AppleLanguages", "(pt-BR)", "-AppleLocale", "pt_BR"]))
        keep("home-large", open(["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL"]))
    }
}
