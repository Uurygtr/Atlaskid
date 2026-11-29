import Foundation
import CryptoKit
import Security

struct ParentAPIError: LocalizedError { let errorDescription: String? }

/// Pins the exact server certificate; Basic X.509 policy validates certificate
/// dates while the pinned digest authenticates the self-signed local server.
final class PinnedSessionDelegate: NSObject, URLSessionDelegate, @unchecked Sendable {
    let fingerprint: String
    init(fingerprint: String) { self.fingerprint = fingerprint.lowercased() }
    func urlSession(_ session: URLSession, didReceive challenge: URLAuthenticationChallenge,
                    completionHandler: @escaping (URLSession.AuthChallengeDisposition, URLCredential?) -> Void) {
        guard challenge.protectionSpace.authenticationMethod == NSURLAuthenticationMethodServerTrust,
              let trust = challenge.protectionSpace.serverTrust,
              let cert = (SecTrustCopyCertificateChain(trust) as? [SecCertificate])?.first else {
            completionHandler(.cancelAuthenticationChallenge, nil); return
        }
        let data = SecCertificateCopyData(cert) as Data
        let digest = SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
        guard digest == fingerprint else { completionHandler(.cancelAuthenticationChallenge, nil); return }
        SecTrustSetPolicies(trust, SecPolicyCreateBasicX509())
        SecTrustSetAnchorCertificates(trust, [cert] as CFArray)
        guard SecTrustEvaluateWithError(trust, nil) else { completionHandler(.cancelAuthenticationChallenge, nil); return }
        completionHandler(.useCredential, URLCredential(trust: trust))
    }
}

enum ParentKeychain {
    static let service = "com.atlaskid.parent"; static let account = "parent-token"
    static func save(_ token: String) throws {
        let query: [String: Any] = [kSecClass as String:kSecClassGenericPassword,kSecAttrService as String:service,kSecAttrAccount as String:account]
        SecItemDelete(query as CFDictionary)
        var item=query;item[kSecValueData as String]=Data(token.utf8);item[kSecAttrAccessible as String]=kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        guard SecItemAdd(item as CFDictionary,nil)==errSecSuccess else { throw ParentAPIError(errorDescription:"Güvenli kayıt başarısız.") }
    }
    static func load() -> String? {
        let query:[String:Any]=[kSecClass as String:kSecClassGenericPassword,kSecAttrService as String:service,kSecAttrAccount as String:account,kSecReturnData as String:true,kSecMatchLimit as String:kSecMatchLimitOne]
        var out:CFTypeRef?;guard SecItemCopyMatching(query as CFDictionary,&out)==errSecSuccess,let data=out as? Data else{return nil};return String(data:data,encoding:.utf8)
    }
}

struct ParentDevice: Decodable, Identifiable {
    let id:String; let state:String?; let remaining_ms:Int?; let last_seen:Double?; let pending:Bool
    let device_status:ParentDeviceStatus?; let device_status_received_at:Double?
    var online:Bool {
        guard let seen=last_seen else { return false }
        let age=Date().timeIntervalSince1970-seen
        return age >= 0 && age <= 20
    }
}
struct ParentDeviceStatus: Decodable { let battery_percent:Int?; let charging:Bool?; let network:String? }
struct DeviceList: Decodable { let devices:[ParentDevice] }
struct PairReply: Decodable { let token:String; let parentId:String; let expiresAt:Int }

final class ParentAPI {
    let base:URL; let fingerprint:String
    init(address:String,fingerprint:String) throws {
        guard let components=URLComponents(string:address.trimmingCharacters(in:.whitespacesAndNewlines)), components.scheme=="https",components.host != nil,components.user == nil,components.password == nil,components.query == nil,components.fragment == nil,components.path.isEmpty || components.path == "/",let base=components.url else { throw ParentAPIError(errorDescription:"Geçerli HTTPS adresi gerekli.") }
        let pin=fingerprint.replacingOccurrences(of:":",with:"").trimmingCharacters(in:.whitespacesAndNewlines).lowercased()
        guard pin.count==64,pin.allSatisfy({$0.isHexDigit && $0.isASCII}) else {throw ParentAPIError(errorDescription:"Sertifika izi geçersiz.")}
        self.base=base;self.fingerprint=pin
    }
    func send<T:Decodable>(_ path:String,body:[String:Any],token:String?=nil,as type:T.Type) async throws -> T {
        let delegate=PinnedSessionDelegate(fingerprint:fingerprint);let session=URLSession(configuration:.ephemeral,delegate:delegate,delegateQueue:nil);defer{session.finishTasksAndInvalidate()}
        var request=URLRequest(url:base.appendingPathComponent(path));request.httpMethod="POST";request.timeoutInterval=10;request.setValue("application/json",forHTTPHeaderField:"Content-Type")
        if let token {request.setValue("Bearer \(token)",forHTTPHeaderField:"Authorization")};request.httpBody=try JSONSerialization.data(withJSONObject:body)
        let (data,response)=try await session.data(for:request);guard let http=response as? HTTPURLResponse,http.statusCode==200 else {throw ParentAPIError(errorDescription:"İstek sunucu tarafından reddedildi.")};return try JSONDecoder().decode(type,from:data)
    }
}
struct CommandReply:Decodable { let status:String }

struct ParentLearningTask: Decodable, Identifiable { let id:String; let title:String; let minutes:Int }
struct TaskListReply: Decodable { let tasks:[ParentLearningTask] }
struct SavedTaskReply: Decodable { let task:ParentLearningTask }

struct ParentLifecycleEvent: Decodable, Identifiable { let id:String; let type:String; let timestamp:Double; let verification:String }
struct ParentAnalyticsReply: Decodable { let timeline:[ParentLifecycleEvent] }
