import Testing
@testable import PicGather

/// 앱 타깃이 시뮬레이터에서 빌드·실행되는지 확인하는 스모크 테스트.
struct HomePlaceholderViewTests {
    @Test @MainActor func showsPreparingMessage() {
        let view = HomePlaceholderView()
        #expect(HomePlaceholderView.message == "PicGather 준비 중")
        _ = view.body
    }
}
