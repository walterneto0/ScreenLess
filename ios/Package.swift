// swift-tools-version:5.9
import PackageDescription

// Only to test the rules without Xcode; the app compiles Core directly
let package = Package(
    name: "ScreenLessCore",
    platforms: [.macOS(.v14)],
    targets: [
        .target(name: "ScreenLessCore", path: "Core"),
        .testTarget(name: "CoreTests", dependencies: ["ScreenLessCore"], path: "Tests/CoreTests"),
    ]
)
