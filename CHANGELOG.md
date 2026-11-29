# Changelog

## Unreleased

### Fixed
- Preserve interrupted recovery operations for retry and prevent new kiosk entry while recovery remains pending.
- Persist an in-progress kiosk entry marker before applying policy and retry rollback after an interrupted entry; report rollback failures rather than hiding them.
- Continue a previously approved session's monotonic countdown when the parent PC is temporarily unavailable; starting a new session still requires parent connectivity.
- Allow normal Back navigation in standard mode, move the child app behind the system launcher after approval, and route Home presses to the launcher during approved standard-mode sessions.
- Generate approval timestamps and expiry from the same clock reading so a request cannot exceed the protocol's five-minute limit by a few milliseconds.
- Keep pending approval and offline notices visible in the parent panel when an older command result exists.
- Report rejected status bar restoration as a recovery failure and continue attempting the remaining recovery actions.
- Keep safe boot, factory reset, date/time and account configuration restrictions out of newly applied managed policies; an earlier safeguard was present only in a temporary copy. Recovery still clears these legacy restrictions.
- Use the same initial time allowance for approval decisions and display.
- Permit a fresh parent response when an unacknowledged response expires.
- Report device ownership separately from managed-mode activation.
- Add a parent-authorized managed-mode exit and attempt to undo every AtlasKid device restriction; preserve suspension recovery records before applying package changes. Physical recovery verification is pending.
- Exclude system apps from suspension and preserve access to platform recovery and account settings in managed mode.

### Added
- Add a guarded, isolated-emulator instrumentation fixture for screen-time expiry; it refuses the production Child package and any Device Owner target.
- Add a time-limited QR pairing flow, preserving TLS certificate pinning and manual pairing fallback.
- Mark debug builds test-only to preserve the development device-owner recovery path.

## 0.4.1-alpha

### Changed
- Use the Android system sans-serif font instead of bundled fonts with unverified redistribution rights.
- Exclude old IDE state and local security-sensitive files from version control.

### Security
- Document the recovery gate before restrictive managed-device tests.
