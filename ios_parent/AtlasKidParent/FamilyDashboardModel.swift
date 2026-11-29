import Foundation
import Combine

@MainActor final class FamilyDashboardModel:ObservableObject {
    @Published var devices:[ParentDevice]=[];@Published var connected=false;@Published var message="";@Published var busy=false
    @Published var address=UserDefaults.standard.string(forKey:"parentAddress") ?? ""
    @Published var fingerprint=UserDefaults.standard.string(forKey:"parentFingerprint") ?? ""
    @Published var code=""; @Published var minutes="30"
    @Published var pairingDetails=""
    @Published var timeline:[ParentLifecycleEvent]=[]; @Published var timelineDevice=""
    @Published var taskTitle=""; @Published var taskMinutes="10"; @Published var taskLimit="1"; @Published var tasks:[ParentLearningTask]=[]
    var paired:Bool { ParentKeychain.load() != nil && UserDefaults.standard.double(forKey:"parentExpires") > Date().timeIntervalSince1970 }
    func usePairingDetails() {
        struct PairingDetails:Decodable { let v:Int; let kind:String; let url:String; let pin:String; let code:String }
        do {
            guard pairingDetails.utf8.count <= 4096, let data=pairingDetails.data(using:.utf8) else { throw ParentAPIError(errorDescription:"Eşleştirme bilgisi geçersiz.") }
            let item=try JSONDecoder().decode(PairingDetails.self,from:data)
            guard item.v==1, item.kind=="atlaskid-parent", item.code.count==8,
                  item.code.allSatisfy({ $0.isASCII && ($0.isNumber || ("A"..."F").contains(String($0))) }) else { throw ParentAPIError(errorDescription:"Eşleştirme bilgisi geçersiz.") }
            _ = try ParentAPI(address:item.url,fingerprint:item.pin)
            address=item.url;fingerprint=item.pin;code=item.code;pairingDetails=""
            message="Bilgiler okundu; güvenli bağlantıyı doğrulayın."
        } catch { message="Eşleştirme bilgisi geçersiz." }
    }
    func pair() async {
        busy=true;defer{busy=false};do{let api=try ParentAPI(address:address,fingerprint:fingerprint);let reply=try await api.send("parent/pair",body:["code":code.uppercased()],as:PairReply.self);try ParentKeychain.save(reply.token);UserDefaults.standard.set(address,forKey:"parentAddress");UserDefaults.standard.set(fingerprint,forKey:"parentFingerprint");UserDefaults.standard.set(reply.expiresAt,forKey:"parentExpires");code="";await refresh()}catch{message=error.localizedDescription}
    }
    func refresh() async {
        do{guard let token=ParentKeychain.load() else {return};let api=try ParentAPI(address:address,fingerprint:fingerprint);let reply=try await api.send("parent/devices",body:[:],token:token,as:DeviceList.self);devices=reply.devices;connected=true;message=""}catch{connected=false;message=error.localizedDescription}
    }
    func decide(_ device:String,approved:Bool) async {await command("parent/decision",body:["deviceId":device,"approve":approved])}
    func setTime(_ device:String) async {guard let n=Int(minutes),(0...1440).contains(n) else {message="Geçerli süre girin.";return};await command("parent/time",body:["deviceId":device,"minutes":n])}
    func pause(_ device:String) async {await command("parent/pause",body:["deviceId":device])}
    func loadTimeline(_ device:String) async {
        do { guard let token=ParentKeychain.load() else{return};let api=try ParentAPI(address:address,fingerprint:fingerprint);let reply=try await api.send("parent/analytics",body:["deviceId":device],token:token,as:ParentAnalyticsReply.self);timeline=reply.timeline;timelineDevice=device } catch { timeline=[];timelineDevice="";message=error.localizedDescription }
    }
    func loadTasks(_ device:String) async {
        do{guard let token=ParentKeychain.load() else{return};let api=try ParentAPI(address:address,fingerprint:fingerprint);let reply=try await api.send("parent/tasks",body:["deviceId":device],token:token,as:TaskListReply.self);tasks=reply.tasks}catch{message=error.localizedDescription}
    }
    func saveTask(_ device:String) async {
        guard !taskTitle.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty,let reward=Int(taskMinutes),(1...120).contains(reward),let limit=Int(taskLimit),(1...20).contains(limit) else {message="Görev ve ödül bilgilerini kontrol edin.";return}
        do{guard let token=ParentKeychain.load() else{return};let api=try ParentAPI(address:address,fingerprint:fingerprint);let task:[String:Any]=["id":UUID().uuidString,"title":taskTitle,"category":"okuma","minutes":reward,"maxRewardsPerDay":limit,"validation":"parent"];let _:SavedTaskReply=try await api.send("parent/task/save",body:["deviceId":device,"task":task],token:token,as:SavedTaskReply.self);taskTitle="";await loadTasks(device)}catch{message=error.localizedDescription}
    }
    private func command(_ path:String,body:[String:Any]) async {
        busy=true;defer{busy=false};do{guard let token=ParentKeychain.load() else {return};let api=try ParentAPI(address:address,fingerprint:fingerprint);let _:CommandReply=try await api.send(path,body:body,token:token,as:CommandReply.self);message="Komut sıraya alındı; tablet sonucunu doğrulayın."}catch{message=error.localizedDescription}
    }
}
