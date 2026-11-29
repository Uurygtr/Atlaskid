"""Create a local TLS certificate without machine-specific executables."""
from datetime import datetime, timedelta, timezone

def ensure_certificate(cert,key):
    if cert.exists() and key.exists():return
    if cert.exists() or key.exists():raise OSError('TLS certificate or key is missing; existing material was not overwritten.')
    from cryptography import x509
    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import rsa
    from cryptography.x509.oid import NameOID
    key.parent.mkdir(parents=True,exist_ok=True)
    private=rsa.generate_private_key(public_exponent=65537,key_size=2048)
    name=x509.Name([x509.NameAttribute(NameOID.COMMON_NAME,'AtlasKid Local')]);now=datetime.now(timezone.utc)
    certificate=(x509.CertificateBuilder().subject_name(name).issuer_name(name).public_key(private.public_key()).serial_number(x509.random_serial_number()).not_valid_before(now-timedelta(minutes=5)).not_valid_after(now+timedelta(days=365)).add_extension(x509.BasicConstraints(ca=False,path_length=None),critical=True).sign(private,hashes.SHA256()))
    key_bytes=private.private_bytes(serialization.Encoding.PEM,serialization.PrivateFormat.PKCS8,serialization.NoEncryption())
    cert_bytes=certificate.public_bytes(serialization.Encoding.PEM)
    with key.open('xb') as f:f.write(key_bytes)
    try:
        with cert.open('xb') as f:f.write(cert_bytes)
    except Exception:
        key.unlink(missing_ok=True);raise
