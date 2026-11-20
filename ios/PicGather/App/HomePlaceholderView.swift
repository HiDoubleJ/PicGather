import DesignSystem
import SwiftUI

/// M0 자리표시 화면. Android의 HomePlaceholder와 같은 문구를 쓴다.
struct HomePlaceholderView: View {
    static let message = "PicGather 준비 중"

    var body: some View {
        Text(Self.message)
            .padding(PGSpacing.md)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

#Preview {
    HomePlaceholderView()
}
