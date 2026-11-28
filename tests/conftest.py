"""Default tests must never open a real network or production tablet store."""
import socket
import pytest
from pathlib import Path

@pytest.fixture(scope='session',autouse=True)
def close_test_interpreter():
    yield
    from tests.tk_support import close
    close()

@pytest.fixture(autouse=True)
def isolated_transport(monkeypatch):
    def forbidden(*args,**kwargs):raise AssertionError('Real network is forbidden in automated tests; use an injected transport')
    monkeypatch.setattr(socket.socket,'connect',forbidden)
    monkeypatch.setattr(socket.socket,'connect_ex',forbidden)
    monkeypatch.setattr(socket.socket,'bind',forbidden)
    monkeypatch.setattr(socket.socket,'sendto',forbidden)
    from parent_console import lan_bridge
    original=lan_bridge.Bridge.__init__
    def guarded(self,folder,*args,**kwargs):
        if Path(folder).resolve()==lan_bridge.DATA.resolve():raise AssertionError('Production device store forbidden in tests')
        return original(self,folder,*args,**kwargs)
    monkeypatch.setattr(lan_bridge.Bridge,'__init__',guarded)
    monkeypatch.setenv('ATLASKID_TEST_MODE','1')
