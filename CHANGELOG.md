# Changelog

## Unreleased

### Added
- Add a time-limited QR pairing flow, preserving TLS certificate pinning and manual pairing fallback.
- Mark debug builds test-only to preserve the development device-owner recovery path.

## 0.4.1-alpha

### Changed
- Use the Android system sans-serif font instead of bundled fonts with unverified redistribution rights.
- Exclude old IDE state and local security-sensitive files from version control.

### Security
- Document the recovery gate before restrictive managed-device tests.
