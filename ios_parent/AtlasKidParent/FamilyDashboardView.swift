import SwiftUI

struct FamilyDashboardView: View {
    @ObservedObject var model: FamilyDashboardModel
    @State private var selection = 0
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: AtlasDesign.spacing) {
                    Text("ATLAS / FAMILY").font(.caption.weight(.bold)).tracking(1.5).foregroundStyle(AtlasDesign.accent)
                    Text(model.paired ? "Ailenin alanı" : "Birlikte başlayalım").font(.largeTitle.bold())
                    Text(model.paired ? "Önemli olan her şey, bir bakışta." : "Ailenin alanını güvenli bir şekilde bağla.").foregroundStyle(.secondary)
                    Image("AcademyLandscape").resizable().scaledToFit().frame(maxHeight: 155).accessibilityHidden(true)
                    if !model.message.isEmpty { Text(model.message).font(.footnote).padding(12).frame(maxWidth:.infinity, alignment:.leading).background(AtlasDesign.surface, in: RoundedRectangle(cornerRadius: 12)) }
                    if !model.paired {
                        AtlasPanel {
                            Text("Güvenli eşleştirme").font(.title3.bold())
                            TextField("Eşleştirme bilgisini yapıştır", text: $model.pairingDetails).textInputAutocapitalization(.never).autocorrectionDisabled().textFieldStyle(.roundedBorder)
                            Button("Bilgiyi kullan") { model.usePairingDetails() }.buttonStyle(.bordered).disabled(model.pairingDetails.isEmpty)
                            TextField("HTTPS adresi", text: $model.address).textInputAutocapitalization(.never).autocorrectionDisabled().textFieldStyle(.roundedBorder)
                            TextField("Sertifika SHA-256", text: $model.fingerprint).textInputAutocapitalization(.never).autocorrectionDisabled().textFieldStyle(.roundedBorder)
                            TextField("Ebeveyn kodu", text: $model.code).textInputAutocapitalization(.characters).textFieldStyle(.roundedBorder)
                            Button("Güvenle bağlan") { Task { await model.pair() } }.buttonStyle(.borderedProminent).disabled(model.busy)
                        }
                    } else {
                        Picker("Bölüm", selection: $selection) { Text("Aile").tag(0); Text("Süre").tag(1); Text("Akademi").tag(2) }.pickerStyle(.segmented)
                        if selection == 0 {
                            HStack { Text("CİHAZLAR").font(.caption.weight(.bold)); Spacer(); Button("Yenile") { Task { await model.refresh() } } }
                            if model.devices.isEmpty { AtlasPanel { Text("Henüz tablet bilgisi yok.").foregroundStyle(.secondary) } }
                            ForEach(model.devices) { device in
                                AtlasPanel {
                                    Label("Tablet", systemImage: "ipad").font(.headline)
                                    Text(device.remaining_ms.map { "\($0 / 60000) dk kaldı" } ?? "Süre bilgisi yok").font(.title2.bold())
                                    Text(device.pending ? "Ebeveyn onayı bekleniyor" : "Bekleyen istek yok").font(.subheadline)
                                    Text(device.state ?? "Durum bilinmiyor").font(.caption).foregroundStyle(.secondary)
                                    Label(device.online ? "Çevrimiçi" : "Çevrimdışı", systemImage: device.online ? "wifi" : "wifi.slash")
                                        .font(.caption.weight(.semibold)).foregroundStyle(device.online ? Color.green : Color.secondary)
                                    if let status=device.device_status {
                                        HStack {
                                            Label(status.battery_percent.map { "%\($0)" } ?? "Pil bilgisi yok", systemImage: status.charging == true ? "battery.100.bolt" : "battery.75")
                                            Spacer()
                                            Text(status.network ?? "Ağ bilgisi yok")
                                        }.font(.caption).foregroundStyle(.secondary)
                                        if let received=device.device_status_received_at {
                                            Text("Son cihaz ölçümü: \(Date(timeIntervalSince1970: received).formatted(date: .abbreviated, time: .shortened))")
                                                .font(.caption2).foregroundStyle(.secondary)
                                        } else {
                                            Text("Cihaz ölçüm zamanı bilinmiyor").font(.caption2).foregroundStyle(.secondary)
                                        }
                                    }
                                }
                            }
                        }
                        if selection == 1 {
                            ForEach(model.devices) { device in
                                AtlasPanel {
                                    Text("İstekler ve oturum").font(.title3.bold())
                                    HStack { Button("Onayla") { Task { await model.decide(device.id, approved: true) } }.buttonStyle(.borderedProminent).disabled(!device.online || !device.pending); Button("Reddet") { Task { await model.decide(device.id, approved: false) } }.buttonStyle(.bordered).disabled(!device.online || !device.pending) }
                                    Divider()
                                    TextField("Dakika", text: $model.minutes).keyboardType(.numberPad).textFieldStyle(.roundedBorder)
                                    Button("Süreyi belirle") { Task { await model.setTime(device.id) } }.buttonStyle(.borderedProminent)
                                    Button("Oturumu durdur") { Task { await model.pause(device.id) } }.buttonStyle(.bordered)
                                    Divider()
                                    Text("Oturum kayıtları").font(.headline)
                                    Text("Yalnızca cihazdan alınan olaylar gösterilir.").font(.caption).foregroundStyle(.secondary)
                                    Button("Kayıtları yükle") { Task { await model.loadTimeline(device.id) } }.buttonStyle(.bordered)
                                    if model.timelineDevice == device.id {
                                        if model.timeline.isEmpty { Text("Kayıtlı olay yok.").foregroundStyle(.secondary) }
                                        ForEach(model.timeline.prefix(20)) { event in
                                            VStack(alignment: .leading) {
                                                Text(event.type.replacingOccurrences(of:"_",with:" ")).font(.subheadline)
                                                Text("\(Date(timeIntervalSince1970:event.timestamp / 1000).formatted(date:.abbreviated,time:.shortened)) · \(event.verification == "DEVICE_REPORTED" ? "Cihaz bildirimi" : "Doğrulama yok")").font(.caption).foregroundStyle(.secondary)
                                            }
                                        }
                                    }
                                }.disabled(model.busy || !device.online)
                            }
                        }
                        if selection == 2 {
                            ForEach(model.devices) { device in
                                AtlasPanel {
                                    Text("Öğrenme ve ödül").font(.title3.bold())
                                    Button("Görevleri yükle") { Task { await model.loadTasks(device.id) } }.buttonStyle(.bordered)
                                    ForEach(model.tasks) { task in Text("\(task.title) · \(task.minutes) dk") }
                                    Divider()
                                    TextField("Yeni okuma görevi", text: $model.taskTitle).textFieldStyle(.roundedBorder)
                                    TextField("Ödül dakikası", text: $model.taskMinutes).keyboardType(.numberPad).textFieldStyle(.roundedBorder)
                                    TextField("Günlük sınır", text: $model.taskLimit).keyboardType(.numberPad).textFieldStyle(.roundedBorder)
                                    Button("Görevi kaydet") { Task { await model.saveTask(device.id) } }.buttonStyle(.borderedProminent)
                                }.disabled(model.busy)
                            }
                        }
                    }
                }.frame(maxWidth: 700, alignment: .leading).padding(24)
            }.background(AtlasDesign.background).tint(AtlasDesign.accent).navigationTitle("AtlasKid").navigationBarTitleDisplayMode(.inline)
             .task {
                 while !Task.isCancelled {
                     if model.paired { await model.refresh() }
                     try? await Task.sleep(nanoseconds: 10_000_000_000)
                 }
             }
        }
    }
}
