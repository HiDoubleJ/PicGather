/// contracts/ 모델 디코딩이 스키마 위반 입력을 거부할 때 던지는 오류.
public enum ContractError: Error, Equatable {
    case unknownField(String)
    case unsupportedVersion(Int)
    /// 필드 값이 스키마 제약(패턴, 최솟값, date-time 형식)을 어겼다.
    case invalidField(String)
}

/// 모르는 필드를 찾기 위해 JSON 객체의 모든 키를 읽는 CodingKey.
struct AnyKey: CodingKey {
    let stringValue: String
    let intValue: Int? = nil
    init?(stringValue: String) { self.stringValue = stringValue }
    init?(intValue: Int) { nil }
}
