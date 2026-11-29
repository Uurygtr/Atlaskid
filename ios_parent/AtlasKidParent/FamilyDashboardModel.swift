import Foundation
import Combine

// Transport authentication has not been implemented yet. These values are set
// only by a future authenticated transport; absent data is never fabricated.
struct DeviceReport: Decodable {
    let state: String?
    let remainingMilliseconds: Int?
    let lastSeen: Double?
    enum CodingKeys: String, CodingKey {
        case state
        case remainingMilliseconds = "remaining_ms"
        case lastSeen = "last_seen"
    }
}

@MainActor
final class FamilyDashboardModel: ObservableObject {
    @Published private(set) var report: DeviceReport?
    @Published private(set) var connected = false
}
