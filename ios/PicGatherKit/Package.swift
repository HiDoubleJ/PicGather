// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "PicGatherKit",
    platforms: [.iOS(.v17), .macOS(.v14)],
    products: [
        .library(name: "PicGatherCore", targets: ["PicGatherCore"]),
        .library(name: "DesignSystem", targets: ["DesignSystem"]),
    ],
    targets: [
        .target(name: "PicGatherCore"),
        .target(name: "DesignSystem"),
        .testTarget(name: "PicGatherCoreTests", dependencies: ["PicGatherCore"]),
    ]
)
