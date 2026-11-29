# Decision log

## Integrated preview work
- Keep the 0.6.0-alpha integrated release unassigned until all acceptance criteria are met; component debug builds do not imply release approval.
- Offline practice is informational and never issues rewards; approved Learn-to-Earn grants remain validated by the existing parent server.
- Transmit only battery percentage, charging boolean and coarse network type/status. Do not collect Wi-Fi names, location or sensor media for this feature.
- Treat device-status reports independently from the latest sync timestamp, so old-client syncs do not make stale battery data appear current.
- Label start-to-submit duration as an estimate including breaks, never as observed active learning time.
- Package Windows data under a stable separate user directory; never silently move existing family secrets or reset a child's pairing.
- Do not enable production kiosk while it may suspend personal applications; verified physical release testing remains open.
