import SwiftUI

/// Semantic system colours adapt independently to iOS Light and Dark appearances.
enum AtlasDesign {
    static let accent = Color(red: 0.36, green: 0.30, blue: 0.65)
    static let background = Color(uiColor: .systemGroupedBackground)
    static let surface = Color(uiColor: .secondarySystemGroupedBackground)
    static let radius: CGFloat = 20
    static let spacing: CGFloat = 20
}

struct AtlasPanel<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        VStack(alignment: .leading, spacing: 14) { content }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(20)
            .background(AtlasDesign.surface, in: RoundedRectangle(cornerRadius: AtlasDesign.radius))
    }
}
