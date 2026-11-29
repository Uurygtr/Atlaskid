"""AtlasKid native WebView shell for a read-only family overview preview.

The current production bridge retains exclusive ownership of family writes.
"""
from parent_console.approval_safety import approval_block_reasons
from pathlib import Path
import base64
import hashlib
import io
import json
import os
import socket
import ssl
import sys
import threading
import time


def family_snapshot(root: Path):
    path = root / 'data' / 'lan' / 'devices.json'
    try:
        raw = json.loads(path.read_text(encoding='utf-8'))
        if not isinstance(raw, dict):
            raise ValueError('Invalid family data')
        devices = []
        for identity, source in raw.items():
            if not isinstance(source, dict):
                continue
            status = source.get('device_status') if isinstance(source.get('device_status'), dict) else {}
            seen = source.get('last_seen', 0)
            seen = seen if isinstance(seen, (int, float)) else 0
            remaining = source.get('remaining_ms')
            remaining = remaining if type(remaining) is int and remaining >= 0 else None
            devices.append({
                'id': str(identity)[-6:], 'lastSeen': seen,
                'online': 0 <= time.time() - seen <= 20,
                'remainingMs': remaining, 'pending': source.get('pending') is True,
                'state': str(source.get('state', 'unknown'))[:50],
                'managed': source.get('capabilities', {}).get('managed_enabled') is True if isinstance(source.get('capabilities'), dict) else False,
                'commandPending': bool(source.get('command')),
                'version': str(source.get('app_version', 'unknown'))[:50],
                'battery': status.get('battery_percent') if type(status.get('battery_percent')) is int else None,
                'charging': status.get('charging') if type(status.get('charging')) is bool else None,
                'network': str(status.get('network', 'unknown'))[:30],
            })
        devices.sort(key=lambda item: item['lastSeen'], reverse=True)
        return {'devices': devices, 'source': 'recorded', 'error': None}
    except (OSError, ValueError, TypeError):
        return {'devices': [], 'source': 'unavailable', 'error': 'Aile verileri okunamadı.'}


class Api:
    def __init__(self, bridge, root):
        self.bridge = bridge
        self.root = root
        self.legacy_requested = False
        self.pair_failures = 0
        self.pair_locked_until = 0.0
        self.pairing_lock = threading.Lock()

    def snapshot(self, suffix=None):
        result = family_snapshot(self.root)
        with self.bridge.lock:
            latest = max(self.bridge.devices.items(), key=lambda item: item[1].get('last_seen', 0), default=(None, {}))
            if suffix is not None:
                try:
                    selected = self._device(suffix)
                    latest = (selected, self.bridge.devices[selected])
                except ValueError:
                    return {**result, 'error': 'Tablet seçimi doğrulanamadı.'}
            if latest[0] and result['devices']:
                shown = next((item for item in result['devices'] if item['id'] == str(latest[0])[-6:]), None)
                if shown is not None:
                    shown['approvalBlockReasons'] = approval_block_reasons(latest[1])
                try:
                    result['learning'] = self.bridge.rewards.progress(latest[0])
                    result['tasks'] = self.bridge.rewards.catalog(latest[0], True)
                    result['analytics'] = self.bridge.rewards.analytics(latest[0])
                except Exception:
                    result['learning'], result['tasks'] = None, []
        return result

    def update_task(self, task_id, minutes, enabled, suffix=None):
        # Change only the selected existing task, preserving all other settings.
        if not isinstance(task_id, str) or type(minutes) is not int or not 1 <= minutes <= 120 or type(enabled) is not bool:
            return {'ok': False, 'message': 'Görev ayarları geçersiz.'}
        try:
            with self.bridge.lock:
                device = self._device(suffix) if suffix is not None else max(self.bridge.devices.items(), key=lambda item: item[1].get('last_seen', 0), default=(None, {}))[0]
                if not device:
                    raise ValueError('Kayıtlı tablet bulunamadı.')
                task = next((t for t in self.bridge.rewards.catalog(device, True) if t['id'] == task_id), None)
                if not task:
                    raise ValueError('Görev bulunamadı; listeyi yenileyin.')
                self.bridge.rewards.configure(device, {**task, 'minutes': minutes, 'enabled': enabled})
            return {'ok': True, 'message': 'Görev ayarları kaydedildi.'}
        except (KeyError, ValueError) as error:
            return {'ok': False, 'message': str(error)}

    def _device(self, suffix):
        """Never silently apply an edit to a different or ambiguous tablet."""
        if not isinstance(suffix, str) or len(suffix) != 6:
            raise ValueError('Önce bir tablet seçin.')
        matches = [key for key in self.bridge.devices if str(key).endswith(suffix)]
        if len(matches) != 1:
            raise ValueError('Tablet seçimi doğrulanamadı.')
        return matches[0]

    def management(self, suffix):
        try:
            with self.bridge.lock:
                device = self._device(suffix)
                snapshot = self.bridge.policies.snapshot(device)
                apps = self.bridge.policies.apps(device)
                analytics = self.bridge.policies.analytics(device)
                return {'ok': True, 'profile': snapshot['profile'],
                        'policies': snapshot['policies'], 'apps': apps,
                        'usage': analytics, 'version': snapshot['version']}
        except (KeyError, ValueError, RuntimeError) as error:
            return {'ok': False, 'message': str(error)}

    def save_profile(self, suffix, profile):
        allowed = {'name', 'birthYear', 'dailyMinutes', 'newAppPolicy', 'allowedFrom', 'allowedUntil'}
        if not isinstance(profile, dict) or set(profile) != allowed:
            return {'ok': False, 'message': 'Profil bilgileri eksik veya geçersiz.'}
        try:
            with self.bridge.lock:
                device = self._device(suffix)
                existing = self.bridge.policies.snapshot(device)['profile']
                self.bridge.update_profile(device, {**existing, **profile})
            return {'ok': True, 'message': 'Profil kaydedildi. Yeni günlük süre bir sonraki yenilemede uygulanır.'}
        except (KeyError, ValueError, RuntimeError) as error:
            return {'ok': False, 'message': str(error)}

    def save_rule(self, suffix, target, kind):
        if kind not in ('APP_ALLOW', 'APP_BLOCK', 'WEB_ALLOW', 'WEB_BLOCK') or not isinstance(target, str):
            return {'ok': False, 'message': 'Kural geçersiz.'}
        try:
            with self.bridge.lock:
                device = self._device(suffix)
                if kind.startswith('APP_') and not any(a['package'] == target and a.get('installed') and a.get('system') is False for a in self.bridge.policies.apps(device)):
                    raise ValueError('Yalnızca bu tablette kayıtlı kullanıcı uygulaması seçilebilir.')
                snapshot = self.bridge.policies.snapshot(device)
                previous = next((p for p in snapshot['policies'] if p['target'] == target and p['type'] == kind), None)
                policy = {**previous, 'enabled': True, 'expiresAt': 0} if previous else {'target': target, 'type': kind}
                self.bridge.update_policy(device, policy)
            return {'ok': True, 'message': 'Kural kaydedildi; tabletin uygulama sonucu bekleniyor.'}
        except (KeyError, ValueError, RuntimeError) as error:
            return {'ok': False, 'message': str(error)}

    def disable_rule(self, suffix, rule_id):
        try:
            with self.bridge.lock:
                device = self._device(suffix)
                rule = next((p for p in self.bridge.policies.snapshot(device)['policies'] if p['id'] == rule_id), None)
                if not rule or not rule['type'].startswith(('APP_', 'WEB_')):
                    raise ValueError('Kural bulunamadı.')
                self.bridge.update_policy(device, {**rule, 'enabled': False})
            return {'ok': True, 'message': 'Kural kapatıldı; tabletin uygulama sonucu bekleniyor.'}
        except (KeyError, ValueError, RuntimeError) as error:
            return {'ok': False, 'message': str(error)}

    def pairing_addresses(self):
        try:
            addresses = sorted({item[4][0] for item in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET)
                                if not item[4][0].startswith('127.')})
            # Android emulator host alias; presented as a choice, never advertised as a LAN address.
            return {'ok': True, 'addresses': addresses, 'emulatorAddress': '10.0.2.2'}
        except OSError:
            return {'ok': False, 'message': 'Ağ adresi bulunamadı.', 'addresses': []}

    def parent_pairing(self, password, address):
        with self.pairing_lock:
            return self._parent_pairing(password, address)

    def _parent_pairing(self, password, address):
        from parent_console.family import FamilyStore
        if time.monotonic() < self.pair_locked_until:
            return {'ok': False, 'message': 'Çok fazla deneme yapıldı; bir dakika sonra tekrar deneyin.'}
        if not isinstance(password, str) or not 1 <= len(password) <= 1024:
            return {'ok': False, 'message': 'Ebeveyn şifresi gerekli.'}
        try:
            allowed = self.pairing_addresses()
            if not allowed.get('ok') or address not in [*allowed['addresses'], allowed['emulatorAddress']]:
                raise ValueError('Geçerli bir yerel ağ adresi seçin.')
            path = self.root / 'data' / 'family.json'
            if not path.is_file():
                raise ValueError('PC ebeveyn şifresi bulunamadı; hesap kurtarmayı kullanın.')
            store = FamilyStore(path)
            if not store.verify(password):
                self.pair_failures += 1
                if self.pair_failures >= 5:
                    self.pair_locked_until = time.monotonic() + 60
                    self.pair_failures = 0
                return {'ok': False, 'message': 'Ebeveyn şifresi doğru değil.'}
            self.pair_failures = 0
            cert = self.root / 'data' / 'lan' / 'cert.pem'
            pin = hashlib.sha256(ssl.PEM_cert_to_DER_cert(cert.read_text(encoding='utf-8'))).hexdigest()
            import qrcode
            with self.bridge.lock:
                code = self.bridge.parents.begin()
            payload = json.dumps({'v': 1, 'kind': 'atlaskid-parent', 'url': f'https://{address}:8765',
                                  'pin': pin, 'code': code}, separators=(',', ':'))
            buffer = io.BytesIO()
            qrcode.make(payload).save(buffer, format='PNG')
            return {'ok': True, 'message': 'Kod tek kullanımlıktır ve beş dakika geçerlidir.',
                    'code': code, 'payload': payload, 'qr': 'data:image/png;base64,' + base64.b64encode(buffer.getvalue()).decode('ascii')}
        except (OSError, KeyError, ValueError, RuntimeError) as error:
            return {'ok': False, 'message': str(error)}

    def open_advanced(self):
        # Switch to the existing complete controls after the new window closes;
        # never run two owners against the same family store.
        import webview
        self.legacy_requested = True
        if webview.windows:
            webview.windows[0].destroy()
        return {'ok': True}

    def command(self, action, minutes=0, suffix=None):
        # Only explicit actions from this local window are accepted. No command
        # can be executed during refresh or application startup.
        if action not in ('approve', 'reject', 'set_time', 'gift_minutes', 'pause_lock'):
            return {'ok': False, 'message': 'Bu işlem desteklenmiyor.'}
        if type(minutes) is not int or not 0 <= minutes <= 1440:
            return {'ok': False, 'message': 'Geçersiz süre.'}
        try:
            with self.bridge.lock:
                if suffix is None:
                    device_id, data = max(self.bridge.devices.items(), key=lambda item: item[1].get('last_seen', 0), default=(None, {}))
                else:
                    device_id = self._device(suffix)
                    data = self.bridge.devices[device_id]
                if not device_id or not 0 <= time.time() - data.get('last_seen', 0) <= 20:
                    raise ValueError('Tablet çevrimdışı; komut gönderilmedi.')
                if data.get('protocol') != 3:
                    raise ValueError('Bu işlem için güncel tablet uygulaması gerekli.')
                if action == 'approve':
                    reasons = approval_block_reasons(data)
                    if reasons: raise ValueError('Güvenli onay: ' + ' '.join(reasons))
                if action in ('approve', 'reject'):
                    self.bridge.decide(device_id, action == 'approve')
                else:
                    self.bridge.send_command(device_id, action, minutes)
            return {'ok': True, 'message': 'Komut sıraya alındı; tabletin yanıtı bekleniyor.'}
        except (KeyError, ValueError) as error:
            return {'ok': False, 'message': str(error)}


def main():
    import webview
    from parent_console.lan_bridge import Bridge, start_lan_server
    base = Path(getattr(sys, '_MEIPASS', Path(__file__).resolve().parent))
    page = base / 'frontend' / 'dist' / 'index.html'
    if not page.is_file():
        raise SystemExit('Frontend build is missing')
    local = os.environ.get('LOCALAPPDATA')
    if not local:
        raise SystemExit('LOCALAPPDATA is required')
    root = Path(local) / 'AtlasKid'
    folder = root / 'data' / 'lan'
    # Fail closed rather than creating a second empty family or competing with
    # the active panel. No existing certificate, key or data is overwritten.
    if not (folder / 'devices.json').is_file() or not (folder / 'cert.pem').is_file() or not (folder / 'key.pem').is_file():
        raise SystemExit('Existing family data or TLS credentials are missing')
    bridge = Bridge(folder)
    server = None
    try:
        server = start_lan_server(bridge, tls_folder=folder)
        api = Api(bridge, root)
        webview.create_window('AtlasKid — Ebeveyn Paneli', page.as_uri(), js_api=api, width=1440, height=920, min_size=(900, 650), background_color='#F3F5FB')
        webview.start(gui='edgechromium', debug=False)
    finally:
        if server is not None:
            server.discovery_stop.set()
            server.shutdown()
            server.server_close()
        bridge.close()
    if api.legacy_requested:
        from parent_console.gui import main as advanced_main
        advanced_main()


if __name__ == '__main__':
    main()
