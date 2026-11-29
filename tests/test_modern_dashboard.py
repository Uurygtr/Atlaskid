"""Verify the read-only modern dashboard never exposes pairing secrets."""
import importlib.util
import json
from pathlib import Path

spec = importlib.util.spec_from_file_location('atlas_modern', Path(__file__).resolve().parents[1] / 'windows_parent' / 'app.py')
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


def test_snapshot_redacts_credentials(tmp_path):
    folder = tmp_path / 'data' / 'lan'
    folder.mkdir(parents=True)
    (folder / 'devices.json').write_text(json.dumps({'device-123456': {'hash': 'secret-hash', 'request': 'secret-request', 'last_seen': 1, 'remaining_ms': 120000, 'device_status': {'battery_percent': 73, 'network': 'wifi'}}}))
    result = module.family_snapshot(tmp_path)
    assert result['devices'][0]['remainingMs'] == 120000
    assert result['devices'][0]['battery'] == 73
    assert 'secret-hash' not in str(result)
    assert 'secret-request' not in str(result)
    assert result['devices'][0]['online'] is False


def test_snapshot_missing_data_is_unavailable(tmp_path):
    assert module.family_snapshot(tmp_path)['source'] == 'unavailable'
