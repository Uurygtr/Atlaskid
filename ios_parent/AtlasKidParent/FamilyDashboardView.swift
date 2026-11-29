import SwiftUI

struct FamilyDashboardView:View {
    @ObservedObject var model:FamilyDashboardModel
    var body:some View {
        NavigationStack {ScrollView {VStack(alignment:.leading,spacing:20){
            Text(model.paired ? "Ailenin alanı" : "Birlikte başlayalım").font(.largeTitle.bold())
            if !model.message.isEmpty {Text(model.message).font(.footnote).foregroundStyle(.secondary)}
            if !model.paired {GroupBox("Güvenli eşleştirme") {VStack {
                TextField("HTTPS adresi",text:$model.address).textInputAutocapitalization(.never).autocorrectionDisabled()
                TextField("Sertifika SHA-256",text:$model.fingerprint).textInputAutocapitalization(.never).autocorrectionDisabled()
                TextField("Ebeveyn kodu",text:$model.code).textInputAutocapitalization(.characters)
                Button("Eşleştir"){Task{await model.pair()}}.disabled(model.busy)
            }}} else {
                Button("Durumu yenile"){Task{await model.refresh()}}
                if model.devices.isEmpty {Text("Henüz tablet bilgisi yok.").foregroundStyle(.secondary)}
                ForEach(model.devices){device in GroupBox("Tablet") {VStack(alignment:.leading,spacing:10){
                    Text(device.state ?? "Durum bilinmiyor")
                    Text(device.remaining_ms.map{"Kalan: \($0 / 60000) dk"} ?? "Kalan süre bilinmiyor")
                    Text(device.pending ? "Ebeveyn onayı bekleniyor" : "Bekleyen istek yok")
                    HStack{Button("Onayla"){Task{await model.decide(device.id,approved:true)}};Button("Reddet"){Task{await model.decide(device.id,approved:false)}}}
                    TextField("Dakika",text:$model.minutes).keyboardType(.numberPad)
                    Button("Süreyi belirle"){Task{await model.setTime(device.id)}}
                    Button("Oturumu durdur"){Task{await model.pause(device.id)}}
                    Divider()
                    Text("Öğrenme ve ödül").font(.headline)
                    Button("Görevleri yükle"){Task{await model.loadTasks(device.id)}}
                    ForEach(model.tasks){task in Text("\(task.title) · \(task.minutes) dk")}
                    TextField("Yeni okuma görevi",text:$model.taskTitle)
                    TextField("Ödül dakikası",text:$model.taskMinutes).keyboardType(.numberPad)
                    TextField("Günlük sınır",text:$model.taskLimit).keyboardType(.numberPad)
                    Button("Görevi kaydet"){Task{await model.saveTask(device.id)}}
                }.disabled(model.busy)}}
            }
        }.frame(maxWidth:700,alignment:.leading).padding()}.navigationTitle("AtlasKid").task{if model.paired {await model.refresh()}}}
    }
}
