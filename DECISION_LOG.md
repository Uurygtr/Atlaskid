# Decision log

## Integration candidate — parent pairing and physical verification
- A parent QR carries the HTTPS address, pinned certificate digest and short-lived one-time code; it is generated only after the existing PC parent password is verified. The QR is an in-person trust transfer, not a replacement for TLS authentication.
- Treat the owner's report of a completed lifecycle as user-reported until the session-start and expiry events or equivalent device evidence are available. Do not weaken recovery evidence or claim acceptance to fill that gap.

## Integrated preview work
- Keep the 0.6.0-alpha integrated release unassigned until all acceptance criteria are met; component debug builds do not imply release approval.
- Offline practice is informational and never issues rewards; approved Learn-to-Earn grants remain validated by the existing parent server.
- Transmit only battery percentage, charging boolean and coarse network type/status. Do not collect Wi-Fi names, location or sensor media for this feature.
- Treat device-status reports independently from the latest sync timestamp, so old-client syncs do not make stale battery data appear current.
- Label start-to-submit duration as an estimate including breaks, never as observed active learning time.
- Package Windows data under a stable separate user directory; never silently move existing family secrets or reset a child's pairing.
- Do not enable production kiosk while it may suspend personal applications; verified physical release testing remains open.


## Product delivery preview — 0.5.13 / 0.1.0-dev

Physical Child debug update and existing-server communication verified. Android Parent and parent API validated against an isolated emulator fixture; Windows preview startup passed. iOS source is uncompiled. Full physical kiosk/recovery lifecycle, packaged server physical pairing and full visual redesign remain outstanding. 0.6.0-alpha is not accepted. See release-manifest.json and CHANGELOG.md.


## Approved design direction — initial implementation

Keep all owner references unchanged. Rust/Cargo and Visual Studio C++ toolchain were not found in the current environment, so a separate Python WebView2 host with React/TypeScript was prototyped while retaining the existing backend. It is a read-only preview, not a replacement for control functions or evidence that Tauri was evaluated with an installed toolchain. Return to the preferred architecture or make an explicit release decision after the required toolchain and features are available.
