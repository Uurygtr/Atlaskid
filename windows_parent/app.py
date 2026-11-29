"""AtlasKid native WebView shell for a read-only family overview preview.

The current production bridge retains exclusive ownership of family writes.
"""
from pathlib import Path
import json
import os
import sys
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
    def snapshot(self):
        root = Path(os.environ.get('LOCALAPPDATA', '')) / 'AtlasKid'
        return family_snapshot(root)


def main():
    import webview
    base = Path(getattr(sys, '_MEIPASS', Path(__file__).resolve().parent))
    page = base / 'frontend' / 'dist' / 'index.html'
    if not page.is_file():
        raise SystemExit('Frontend build is missing')
    webview.create_window('AtlasKid — Aileye genel bakış', page.as_uri(), js_api=Api(), width=1440, height=920, min_size=(900, 650), background_color='#F3F5FB')
    webview.start(gui='edgechromium', debug=False)


if __name__ == '__main__':
    main()
