# AtlasKid project status

Audit date: 2026-11-29 (Europe/Istanbul). Baseline: `f75078d7098e459fc55510f172cf49ed11c646fe`, GitHub `main`. The inspected tree contains 17 tracked files, including placeholders and empty package markers. The connected repository exposed one branch and zero Actions runs. Any separate local or remote codebase remains outside this audit.

## Architecture

`Baslat.cmd` launches the Python CLI in `parent_console/__main__.py`. The console uses one in-process `MockDevice` and a background tick every 100 ms serialized with commands by an RLock. `mock_device/device.py` holds remaining time, lock state and simulated connectivity in memory and measures elapsed time with a monotonic clock. `shared/events.py` creates UTC audit events. The console appends events to a local JSON Lines file. The runtime imports only Python standard library modules and local modules. There is no dependency manifest, Android build, deployment configuration or database schema in the audited tree.

| Capability | Status | Evidence |
|---|---|---|
| Start, pause/resume, expiry, one-time expiry event, bonuses and validation | VERIFIED | MockDevice unit tests and live CLI process expiry test |
| Local lock/unlock and simulated connectivity | VERIFIED | Device unit tests. The connectivity flag does not pause the timer and does not control real networking. |
| Local text parent console and event log | VERIFIED | CLI command, startup and log failure tests |
| Commercial parent panel | PARTIALLY IMPLEMENTED | Local CLI only. No graphical or web panel, device management, profiles, approvals, analytics or notifications. |
| Session persistence and recovery | NOT IMPLEMENTED | Restart creates a fresh simulator. The log does not reload session state. |
| Android child experience and design assets | NOT IMPLEMENTED | android_app contains only .gitkeep. No rendered Android UI, permissions, assets or accessibility evidence. |
| Backend, database, APIs, authentication, pairing and sync | NOT IMPLEMENTED | No service, schema, API contracts, credentials flow or device transport. |
| Pending requests, approvals, rejections, WAITING_FOR_PARENT and cleanup | NOT IMPLEMENTED | No request type, store or state transitions for these flows. |
| Device Owner, allowlist, lock task, boot recovery and unenrollment | NOT IMPLEMENTED | No manifest, DPC, capability detection or managed-device tests. |
| Production installation, release artifact and Play declarations | BLOCKED | Requires an Android build and a registered account for Console submission. |

## Baseline test evidence

Windows, Python 3.13.15, `python -m unittest discover -s tests -v`. PASSED 9, FAILED 0 (0.546 seconds). The tests cover countdown and pause, expiry and explicit unlock, a single expiry event, simulated internet behavior, invalid durations, CLI commands and JSON logs, invalid startup options, log write failure and expiry while awaiting CLI input. Android emulator and hardware, API integration, cross-family isolation, update and release tests were NOT RUN because the implementations are absent.

## UI and engineering findings

The CLI communicates state with commands and text. It supplies no visual evidence for the intended family experience. The simulator keeps all events in memory. Partial file writes may produce duplicate lines on retry because the saved offset advances only after an entire append succeeds. Returning to the application after a process restart restores neither timer nor lock state. Preserve current simulation behavior as a regression reference while defining production recovery semantics.

## Security and production readiness

Prioritize a threat model for household isolation, parent authorization, secure pairing, device identity, token lifecycle, replay protection, safe device recovery, data deletion and command auditability. Today the CLI trusts the operator of the local process. There is no network surface here to validate TLS, authorization or rate limiting. No production database, backup, observability, health checks, CI or signed AAB exists in this tree. Confirm launch markets and actual processing with qualified privacy review before choosing obligations for KVKK, GDPR or COPPA. See GOOGLE_PLAY_COMPLIANCE.md and RELEASE_ROADMAP.md.
