import Foundation

// SHARED-CANDIDATE: 검증(date-time). 사유: Android·Backend에도 같은 규칙이 있고 Device.createdAt은 OOS-2로 아직 쓰지 않는다.

/// 계약의 `format: date-time` (RFC 3339) 검사.
/// 구분자 T, 시간대(Z 또는 ±hh:mm) 필수, 소수점 초 허용, 대소문자 t/z 허용 (RFC 3339 5.6 NOTE), 초 60(윤초) 허용.
enum Rfc3339 {
    static func isDateTime(_ value: String) -> Bool {
        let pattern = #/^(\d{4})-(\d{2})-(\d{2})[Tt](\d{2}):(\d{2}):(\d{2})(?:\.\d+)?(?:[Zz]|[+-](\d{2}):(\d{2}))$/#
        guard let match = value.wholeMatch(of: pattern),
              let year = Int(match.1), let month = Int(match.2), let day = Int(match.3),
              let hour = Int(match.4), let minute = Int(match.5), let second = Int(match.6)
        else { return false }
        let offsetHour = match.7.flatMap { Int($0) } ?? 0
        let offsetMinute = match.8.flatMap { Int($0) } ?? 0
        guard (1...12).contains(month), day >= 1, day <= daysInMonth(year: year, month: month) else { return false }
        return hour <= 23 && minute <= 59 && second <= 60 && offsetHour <= 23 && offsetMinute <= 59
    }

    private static func daysInMonth(year: Int, month: Int) -> Int {
        switch month {
        case 2: isLeapYear(year) ? 29 : 28
        case 4, 6, 9, 11: 30
        default: 31
        }
    }

    private static func isLeapYear(_ year: Int) -> Bool {
        (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
    }
}
