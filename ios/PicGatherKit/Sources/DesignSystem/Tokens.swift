import SwiftUI

/// 간격 토큰. 화면 코드에서 숫자를 직접 쓰지 않고 이 토큰을 쓴다.
public enum PGSpacing {
    public static let xs: CGFloat = 4
    public static let sm: CGFloat = 8
    public static let md: CGFloat = 16
    public static let lg: CGFloat = 24
    public static let xl: CGFloat = 32
}

/// 색상 토큰. Android core/designsystem 의 Brand 색과 맞춘다.
public enum PGColor {
    public static let brand = Color(red: 0x2F / 255, green: 0x6F / 255, blue: 0xED / 255)
}
