import XCTest

final class PomipawUITests: XCTestCase {
    private var app: XCUIApplication!

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(en)", "-AppleLocale", "en_US"]
        app.launch()
        XCTAssertTrue(app.staticTexts["Pomi’s tea room"].waitForExistence(timeout: 12))
    }

    func testCaptureInteractiveDemo() throws {
        capture("01-tea-room")

        app.buttons["Say hello to Pomi"].tap()
        // The hosted simulator can take several seconds to render the greeting
        // after the tap while SwiftUI finishes its transition.
        XCTAssertTrue(app.staticTexts["A flower for you!"].waitForExistence(timeout: 10))
        app.buttons["15 min"].tap()
        app.buttons["timer-action"].tap()
        XCTAssertTrue(app.buttons["timer-action"].label == "Pause")
        capture("02-focus-running")
        app.buttons["timer-action"].tap()
        XCTAssertTrue(app.buttons["timer-action"].label == "Resume")

        app.buttons["room-settings"].tap()
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 5))
        capture("03-settings")
        app.buttons["Done"].tap()

        app.tabBars.buttons["Tea shelf"].tap()
        XCTAssertTrue(app.navigationBars["Tea shelf"].waitForExistence(timeout: 5))
        capture("04-tea-shelf")

        app.tabBars.buttons["Journal"].tap()
        XCTAssertTrue(app.navigationBars["Journal"].waitForExistence(timeout: 5))
        capture("05-journal")

        app.tabBars.buttons["Tea room"].tap()
        app.buttons["open-plus"].tap()
        XCTAssertTrue(app.staticTexts["Pomipaw Plus"].waitForExistence(timeout: 5))
        capture("06-plus")
    }

    private func capture(_ name: String) {
        let attachment = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
