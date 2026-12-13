import Foundation
import Testing
@testable import PicGatherCore

/// contracts/fixtures/asset/*.json 왕복 테스트와 스키마 위반 거부 테스트 (ADR-0006).
struct AssetContractTests {
    // SHARED-CANDIDATE: 테스트 지원(fixture 로더). 사유: DeviceContractTests와 같은 경로 계산이지만 공유 Testing 타깃은 아직 없다 (가이드 4.3 ⏳).
    static let fixtureDir: URL = URL(fileURLWithPath: #filePath)
        .deletingLastPathComponent() // PicGatherCoreTests
        .deletingLastPathComponent() // Tests
        .deletingLastPathComponent() // PicGatherKit
        .deletingLastPathComponent() // ios
        .deletingLastPathComponent() // repo root
        .appendingPathComponent("contracts/fixtures/asset")

    static func fixtures() throws -> [URL] {
        try FileManager.default
            .contentsOfDirectory(at: fixtureDir, includingPropertiesForKeys: nil)
            .filter { $0.pathExtension == "json" }
            .sorted { $0.lastPathComponent < $1.lastPathComponent }
    }

    /// 첫 번째 유효 fixture에서 `field`만 `value`로 바꾼 JSON.
    static func validWith(_ field: String, _ value: Any) throws -> Data {
        let url = try #require(try fixtures().first)
        var object = try #require(try JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any])
        object[field] = value
        return try JSONSerialization.data(withJSONObject: object)
    }

    static func decode(_ data: Data) throws -> Asset {
        try JSONDecoder().decode(Asset.self, from: data)
    }

    @Test func fixturesExist() throws {
        #expect(try !Self.fixtures().isEmpty)
    }

    @Test func everyFixtureRoundTrips() throws {
        for url in try Self.fixtures() {
            let raw = try Data(contentsOf: url)
            let reEncoded = try JSONEncoder().encode(try Self.decode(raw))
            let lhs = try JSONSerialization.jsonObject(with: raw) as? NSDictionary
            let rhs = try JSONSerialization.jsonObject(with: reEncoded) as? NSDictionary
            #expect(lhs == rhs, "\(url.lastPathComponent)")
        }
    }

    @Test func unknownFieldIsRejected() throws {
        let data = try Self.validWith("extra", true)
        #expect(throws: ContractError.unknownField("extra")) { try Self.decode(data) }
    }

    @Test(arguments: [1, 3])
    func unsupportedSchemaVersionIsRejected(version: Int) throws {
        let data = try Self.validWith("schemaVersion", version)
        #expect(throws: ContractError.unsupportedVersion(version)) { try Self.decode(data) }
    }

    @Test func webpMimeTypeIsAccepted() throws {
        #expect(try Self.decode(try Self.validWith("mimeType", "image/webp")).mimeType == .webp)
    }

    @Test(arguments: [
        ("sha256", "A" + String(repeating: "a", count: 63)),
        ("sha256", String(repeating: "a", count: 63)),
        ("sourceDeviceId", "dev_01"),
        ("sourceDeviceId", "dev ios 01"),
        ("capturedAt", "2026-11-18T23:41:07"),
        ("capturedAt", "2026-11-18"),
        ("capturedAt", "2026-11-18 23:41:07Z"),
        ("capturedAt", "2026-02-30T10:00:00Z"),
        ("capturedAt", "2026-11-18T24:00:00Z"),
        ("capturedAt", "2026-11-18T10:00:00+24:00")
    ])
    func malformedStringIsRejected(field: String, value: String) throws {
        let data = try Self.validWith(field, value)
        #expect(throws: ContractError.invalidField(field)) { try Self.decode(data) }
    }

    @Test func byteSizeBelowOneIsRejected() throws {
        let data = try Self.validWith("byteSize", 0)
        #expect(throws: ContractError.invalidField("byteSize")) { try Self.decode(data) }
    }

    @Test(arguments: [("mediaType", "audio"), ("mimeType", "image/gif")])
    func valueOutsideEnumIsRejected(field: String, value: String) throws {
        let data = try Self.validWith(field, value)
        #expect(throws: DecodingError.self) { try Self.decode(data) }
    }

    @Test(arguments: ["2026-11-18T23:41:07.123456-05:30", "2026-11-18t23:41:07z", "2028-02-29T00:00:00Z"])
    func rfc3339CapturedAtVariantIsAccepted(capturedAt: String) throws {
        #expect(try Self.decode(try Self.validWith("capturedAt", capturedAt)).capturedAt == capturedAt)
    }
}
