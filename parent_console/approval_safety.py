"""Shared fail-closed eligibility for parent-initiated screen-time approval."""
import time

def approval_block_reasons(device, now=None, expected_locked=True):
    now = time.time() if now is None else now
    seen = device.get('last_seen', 0)
    age = now - seen if type(seen) in (int, float) else float('inf')
    reasons = []
    if not 0 <= age <= 20: reasons.append('Tablet çevrimiçi değil.')
    if device.get('protocol') != 3: reasons.append('Güncel güvenli tablet protokolü gerekli.')
    caps = device.get('capabilities')
    if expected_locked and (device.get('policy_client') is True or (isinstance(caps,dict) and caps.get('device_owner') == 'available')):
        daily = device.get('daily_budget_ms')
        if type(daily) is not int or not 0 <= daily <= 86400000:
            reasons.append('Günlük toplam süre doğrulanmadı; güncel tablet uygulaması gerekli.')
        elif daily == 0:
            reasons.append('Günlük toplam ekran süresi doldu veya cihaz saati doğrulanamadı.')
    if not isinstance(caps, dict):
        return reasons + ['Cihaz güvenlik durumu bilinmiyor.']
    if isinstance(caps.get('engine'), dict) and caps['engine'].get('internetProtection') == 'REQUIRED_INTERNET_PROTECTION_UNAVAILABLE':
        reasons.append('REQUIRED_INTERNET_PROTECTION_UNAVAILABLE: Gerekli internet koruması kullanılamıyor.')
    if caps.get('managed_enabled') is False:
        # A failed managed-mode entry rolls the device back to unmanaged mode.
        # That is not equivalent to an intentionally unmanaged, healthy device.
        if caps.get('device_owner') == 'available':
            reasons.append('Device Owner cihazında yönetilen kiosk etkin değil.')
        if caps.get('maintenance') is True:
            reasons.append('Ebeveyn bakım modu etkin.')
        if caps.get('runtime_error'):
            reasons.append('Tablet hata durumu var; güvenli onay kullanılamaz.')
        return reasons
    if caps.get('managed_enabled') is not True:
        return reasons + ['Yönetilen mod durumu bilinmiyor.']
    if caps.get('device_owner') != 'available': reasons.append('Device Owner doğrulanmadı.')
    if caps.get('maintenance') is not False: reasons.append('Ebeveyn bakım modu etkin veya durumu bilinmiyor.')
    if caps.get('lock_task_active') is not expected_locked: reasons.append('Oturumun beklenen kiosk durumu doğrulanmadı.')
    if caps.get('runtime_error') != '': reasons.append('Tablet hata durumu var veya bilinmiyor.')
    if not isinstance(caps.get('engine'), dict) or caps['engine'].get('background') != 'BACKGROUND_MONITORING_AVAILABLE': reasons.append('Arka plan zamanlayıcısı doğrulanmadı.')
    evidence = caps.get('recovery_evidence')
    if not isinstance(evidence, dict) or type(evidence.get('schema')) is not int or evidence.get('schema') != 1:
        reasons.append('Bu uygulama kurulumu için kurtarma kanıtı yok.')
    else:
        if evidence.get('offline_fixture_recovery') is not True: reasons.append('Çevrimdışı kilit ve test uygulaması kurtarması doğrulanmadı.')
        if evidence.get('maintenance_reboot') is not True: reasons.append('Bakımın yeniden başlatmada korunması doğrulanmadı.')
    return reasons
