# Google Play preparation

Status: assessment incomplete; no compliance or release readiness claim. No Play account is required for this preparatory work.

See [RELEASE_COMPLIANCE_MATRIX.md](RELEASE_COMPLIANCE_MATRIX.md) for the dated, cross-platform evidence and gaps.

- Recheck official Play policies at submission time, including monitoring disclosure, target audience, Families, data safety, sensitive permissions, package visibility, foreground services, and account deletion.
- Verify commercial consumer provisioning separately from the development-only Device Owner setup.
- Prepare a signed release AAB, verify dependencies and 16 KB compatibility, and document artifact SHA-256 and signing custody. Never commit signing keys.
- Complete privacy/data inventory, retention and deletion design, support and legal pages, release screenshots, and review instructions before submission.
- Validate recovery, authentication, authorization, offline behavior, localization, accessibility, and actual physical-device flows.
- Android targetSdk 36 matches the published target requirement checked 2026-11-29: https://support.google.com/googleplay/android-developer/answer/11926878 . Recheck before submission.
- Monitoring policy: https://support.google.com/googleplay/android-developer/answer/18265346 . Determine applicability and retain evidence rather than assuming compliance.
