import Foundation

/// contracts/schemas/asset.schema.json (schemaVersion 2) 의 Swift 표현. 스키마 제약은 디코딩할 때 검사한다.
/// v1은 받지 않는다 (운영 데이터 없음).
public struct Asset: Codable, Equatable, Sendable {
    public static let currentSchemaVersion = 2

    public enum MediaType: String, Codable, Sendable {
        case image
        case video
    }

    public enum MimeType: String, Codable, Sendable {
        case jpeg = "image/jpeg"
        case heic = "image/heic"
        case png = "image/png"
        case webp = "image/webp"
        case mp4 = "video/mp4"
        case quicktime = "video/quicktime"
    }

    public let schemaVersion: Int
    public let sha256: String
    public let sourceDeviceId: String
    public let mediaType: MediaType
    public let mimeType: MimeType
    public let byteSize: Int64
    public let capturedAt: String

    public init(
        schemaVersion: Int = Asset.currentSchemaVersion,
        sha256: String,
        sourceDeviceId: String,
        mediaType: MediaType,
        mimeType: MimeType,
        byteSize: Int64,
        capturedAt: String
    ) {
        self.schemaVersion = schemaVersion
        self.sha256 = sha256
        self.sourceDeviceId = sourceDeviceId
        self.mediaType = mediaType
        self.mimeType = mimeType
        self.byteSize = byteSize
        self.capturedAt = capturedAt
    }

    private enum CodingKeys: String, CodingKey, CaseIterable {
        case schemaVersion, sha256, sourceDeviceId, mediaType, mimeType, byteSize, capturedAt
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
        guard schemaVersion == Self.currentSchemaVersion else { throw ContractError.unsupportedVersion(schemaVersion) }
        sha256 = try container.decode(String.self, forKey: .sha256)
        guard sha256.wholeMatch(of: #/[a-f0-9]{64}/#) != nil else { throw ContractError.invalidField("sha256") }
        sourceDeviceId = try container.decode(String.self, forKey: .sourceDeviceId)
        // SHARED-CANDIDATE: 계약 패턴(기기 ID). 사유: device 스키마 deviceId와 같지만 Device는 검사하지 않고 이번 범위에서 바꾸지 않는다 (OOS-2).
        guard sourceDeviceId.wholeMatch(of: #/[A-Za-z0-9_-]{8,64}/#) != nil else {
            throw ContractError.invalidField("sourceDeviceId")
        }
        mediaType = try container.decode(MediaType.self, forKey: .mediaType)
        mimeType = try container.decode(MimeType.self, forKey: .mimeType)
        byteSize = try container.decode(Int64.self, forKey: .byteSize)
        guard byteSize >= 1 else { throw ContractError.invalidField("byteSize") }
        capturedAt = try container.decode(String.self, forKey: .capturedAt)
        guard Rfc3339.isDateTime(capturedAt) else { throw ContractError.invalidField("capturedAt") }
    }
}
