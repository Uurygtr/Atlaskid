from parent_console.paths import application_root
import sys

def test_packaged_data_uses_persistent_local_appdata(tmp_path,monkeypatch):
    monkeypatch.setattr(sys,'frozen',True,raising=False)
    monkeypatch.setenv('LOCALAPPDATA',str(tmp_path))
    assert application_root()==tmp_path/'AtlasKid'

def test_source_data_stays_with_repository():
    assert (application_root()/'parent_console').is_dir()
