import SwiftUI

struct FamilyDashboardView: View {
    @ObservedObject var model: FamilyDashboardModel
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    Text("Ailenin güvenlik merkezi")
                        .font(.largeTitle.bold())
                    Text(model.connected ? "Bağlı" : "Bağlantı kurulmadı")
                        .font(.headline)
                        .foregroundStyle(model.connected ? Color.green : Color.secondary)
                    GroupBox("Tablet durumu") {
                        LabeledContent("Oturum", value: model.report?.state ?? "Bilinmiyor")
                        LabeledContent("Kalan süre", value: remaining)
                        LabeledContent("Konum", value: "Kullanılamıyor")
                    }
                    Text("Bu ön sürümde eşleştirme ve canlı veri bağlantısı henüz uygulanmadı.")
                        .font(.footnote).foregroundStyle(.secondary)
                }
                .frame(maxWidth: 700, alignment: .leading)
                .padding()
            }
            .navigationTitle("AtlasKid")
        }
    }
    private var remaining: String {
        guard let value = model.report?.remainingMilliseconds else { return "Bilinmiyor" }
        return "\(value / 60000) dk"
    }
}
