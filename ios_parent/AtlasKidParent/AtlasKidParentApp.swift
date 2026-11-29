import SwiftUI

@main
struct AtlasKidParentApp: App {
    @StateObject private var model = FamilyDashboardModel()
    var body: some Scene {
        WindowGroup { FamilyDashboardView(model: model) }
    }
}
