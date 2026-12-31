import XCTest

/// Opens each screen with made-up data and keeps a picture of it.
@MainActor
final class ScreensTest: XCTestCase {
    private func open(_ arguments: [String] = [], dark: Bool = false) -> XCUIApplication {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-demo"] + (dark ? ["-dark"] : []) + arguments
        app.launch()
        return app
    }

    private func keep(_ name: String, _ app: XCUIApplication) {
        // Ends the transition between screens
        Thread.sleep(forTimeInterval: 1.5)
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
        app.swipeUp()
        keep("home-middle", app)
        app.swipeUp()
        app.swipeUp()
        keep("home-end", app)
        app.buttons["Add app"].firstMatch.tap()
        keep("add", app)
        app.buttons["Back"].firstMatch.tap()
        for _ in 0..<4 { app.swipeDown() }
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
        app.buttons["Open the site without short videos"].tap()
        // The real website: only a picture, because it may refuse the test computer
        Thread.sleep(forTimeInterval: 12)
        keep("site", app)
    }

    func testLooks() {
        keep("home-dark", open(dark: true))
        keep("home-arabic", open(["-AppleLanguages", "(ar)", "-AppleLocale", "ar_EG"]))
        keep("home-portuguese", open(["-AppleLanguages", "(pt-BR)", "-AppleLocale", "pt_BR"]))
        let large = open(["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL"], dark: true)
        keep("home-large", large)
        tap("Screen time", large)
        keep("usage-large", large)
    }
}
