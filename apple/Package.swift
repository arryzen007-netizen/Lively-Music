// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "LivelyMusic",
    platforms: [
        .iOS(.v16),
        .macOS(.v13),
    ],
    products: [
        .library(name: "LivelyMusic", targets: ["LivelyMusic"]),
    ],
    targets: [
        .target(
            name: "LivelyMusic",
            path: "LivelyMusic"
        ),
    ]
)
