import ssl
import pytest
from parent_console.certificates import ensure_certificate

def test_certificate_creation_and_no_overwrite(tmp_path):
    cert=tmp_path/'cert.pem';key=tmp_path/'key.pem';ensure_certificate(cert,key)
    context=ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER);context.load_cert_chain(cert,key)
    original=(cert.read_bytes(),key.read_bytes());ensure_certificate(cert,key)
    assert (cert.read_bytes(),key.read_bytes())==original

def test_partial_certificate_is_never_overwritten(tmp_path):
    cert=tmp_path/'cert.pem';key=tmp_path/'key.pem';key.write_text('preserve')
    with pytest.raises(OSError):ensure_certificate(cert,key)
    assert key.read_text()=='preserve' and not cert.exists()
