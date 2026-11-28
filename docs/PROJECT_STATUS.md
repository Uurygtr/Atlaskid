# Project status

Updated: 2026-11-29. Source and development tablet: 0.5.1-alpha, versionCode 7. Device Owner and test-only admin remain active; lock task was NONE after update.

- IMPLEMENTED BUT NOT VERIFIED ON DEVICE: QR pairing using Google Play services code scanner; scanner module may require download and manual entry remains available.
- VERIFIED: the PC received recent protocol 3 synchronization after the update. The QR scan itself has not been verified end-to-end.
- VERIFIED on the development tablet: a new request reached the PC, rejection returned the tablet to waiting, a subsequent request was approved, and the session entered CHILD_ACTIVE with the timer decreasing. The PC clock was synchronized before testing. Managed kiosk remained disabled; pause stopped the session but returned PERMISSION_REQUIRED for navigation restriction.
- FIXED: response expiry retry in the panel, and consistent initial allowance during approval. Retest these after deployment to other environments.

- VERIFIED: Android device owner on the development SM-X230; installed versionCode 4; lock task state NONE during read-only inspection.
- VERIFIED: 83 Python tests and 10 Android JVM tests passed in an isolated source copy on 2026-11-29, before the system-font change.
- IMPLEMENTED BUT NOT VERIFIED: parent maintenance mode, managed lock task, device recovery, live approval and synchronization on the current installation.
- BLOCKED: restrictive kiosk acceptance until authorized parent and offline recovery are verified; do not enable policies as part of preparation.
- NOT VERIFIED: production bundle, release signing, policy compliance, store distribution, and complete security review.
- The Android test build on the device is testOnly. Do not remove ownership or reset the device without explicit authorization.
- Existing local data, private keys, and test-device state must not be committed or changed.
