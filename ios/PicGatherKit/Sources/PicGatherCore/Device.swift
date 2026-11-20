import Foundation

/// contracts/schemas/device.schema.json (schemaVersion 1) 의 Swift 표현.
public struct Device: Codable, Equatable, Sendable {
    public enum Platform: String, Codable, Sendable {
        case android
        case ios
    }

    public let schemaVersion: Int
    public let deviceId: String
    public let platform: Platform
    public let displayName: String
    public let appVersion: String?
    public let createdAt: String

    public init(
        schemaVersion: Int = 1,
        deviceId: String,
        platform: Platform,
        displayName: String,
        appVersion: String? = nil,
        createdAt: String
    ) {
        self.schemaVersion = schemaVersion
        self.deviceId = deviceId
        self.platform = platform
        self.displayName = displayName
        self.appVersion = appVersion
        self.createdAt = createdAt
    }

    private enum CodingKeys: String, CodingKey, CaseIterable {
        case schemaVersion, deviceId, platform, displayName, appVersion, createdAt
    }

    /// 스키마의 additionalProperties=false 에 맞춰 모르는 필드를 거부한다.
    public init(from decoder: any Decoder) throws {
        let known = Set(CodingKeys.allCases.map(\.stringValue))
        let any = try decoder.container(keyedBy: AnyKey.self)
        if let unknown = any.allKeys.first(where: { !known.contains($0.stringValue) }) {
            throw ContractError.unknownField(unknown.stringValue)
        }
        let container = try decoder.container(keyedBy: CodingKeys.self)
        schemaVersion = try container.decode(Int.self, forKey: .schemaVersion)
        guard schemaVersion == 1 else { throw ContractError.unsupportedVersion(schemaVersion) }
        deviceId = try container.decode(String.self, forKey: .deviceId)
        platform = try container.decode(Platform.self, forKey: .platform)
        displayName = try container.decode(String.self, forKey: .displayName)
        appVersion = try container.decodeIfPresent(String.self, forKey: .appVersion)
        createdAt = try container.decode(String.self, forKey: .createdAt)
    }
}

public enum ContractError: Error, Equatable {
    case unknownField(String)
    case unsupportedVersion(Int)
}

private struct AnyKey: CodingKey {
    let stringValue: String
    let intValue: Int? = nil
    init?(stringValue: String) { self.stringValue = stringValue }
    init?(intValue: Int) { nil }
}
