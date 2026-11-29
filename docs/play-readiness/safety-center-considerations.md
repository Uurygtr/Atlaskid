# Safety Center privacy and store considerations

Review date: 2026-11-29. These are release blockers to verify for each future feature, not a claim of store approval.

- The current Windows Safety Center only presents already authenticated paired-device data. It does not collect location or activate cameras or microphones.
- Calls must require explicit acceptance on the receiving device before capture, visible session indicators, authenticated transport, and no recording by default.
- Android foreground services requiring while-in-use camera, microphone or location permissions have restrictions on background start, with specified platform exceptions: https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- Google Play background location requires an appropriate core use case, disclosure and permission declaration/review: https://support.google.com/googleplay/android-developer/answer/9799150?hl=en
- Child-directed apps must be assessed against the Google Play Families policy, Data Safety, monitoring-app disclosures, and applicable permission restrictions. Do not request background location until necessary and reviewed.
- Apple requires informed consent and clear recording indicators for camera, microphone and related capture, and an accessible privacy policy: https://developer.apple.com/app-store/review/guidelines/
- Local-network pairing alone does not enable secure access while either device is outside the local network. Remote access requires a separately designed authenticated architecture and independent review.
