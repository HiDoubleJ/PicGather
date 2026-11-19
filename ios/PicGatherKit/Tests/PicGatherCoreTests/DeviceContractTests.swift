import Foundation
import Testing
@testable import PicGatherCore

/// contracts/fixtures/device/*.json 왕복 테스트 (ADR-0006).
struct DeviceContractTests {
    static let fixtureDir: URL = URL(fileURLWithPath: #filePath)
        .deletingLastPathComponent() // PicGatherCoreTests
        .deletingLastPathComponent() // Tests
        .deletingLastPathComponent() // PicGatherKit
        .deletingLastPathComponent() // ios
        .deletingLastPathComponent() // repo root
        .appendingPathComponent("contracts/fixtures/device")

    static func fixtures() throws -> [URL] {
        try FileManager.default
            .contentsOfDirectory(at: fixtureDir, includingPropertiesForKeys: nil)
            .filter { $0.pathExtension == "json" }
            .sorted { $0.lastPathComponent < $1.lastPathComponent }
    }

    @Test func fixturesExist() throws {
        #expect(try !Self.fixtures().isEmpty)
    }

    @Test func everyFixtureRoundTrips() throws {
        for url in try Self.fixtures() {
            let raw = try Data(contentsOf: url)
            let device = try JSONDecoder().decode(Device.self, from: raw)
            let reEncoded = try JSONEncoder().encode(device)
            let lhs = try JSONSerialization.jsonObject(with: raw) as? NSDictionary
            let rhs = try JSONSerialization.jsonObject(with: reEncoded) as? NSDictionary
            #expect(lhs == rhs, "\(url.lastPathComponent)")
        }
    }

    @Test func unknownFieldIsRejected() throws {
        let url = try #require(try Self.fixtures().first)
        var object = try #require(try JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any])
        object["extra"] = true
        let data = try JSONSerialization.data(withJSONObject: object)
        #expect(throws: ContractError.unknownField("extra")) {
            try JSONDecoder().decode(Device.self, from: data)
        }
    }
}
