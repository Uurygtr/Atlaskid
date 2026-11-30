# AtlasKid engineering instructions

- Preserve user changes and never rewrite history or force push. Work outside main and keep commits reviewable.
- Treat the OneDrive working tree as potentially newer than the remote. Inspect status, source version and commit before editing.
- Never commit credentials, private keys, local databases, personal data, IDE state, or build outputs. Verify third-party asset licenses.
- Do not change the application ID, enable restrictive device policies, remove device ownership, reset a device, or delete accounts without explicit authorization and a verified recovery plan.
- The owner grants standing authorization for routine, safe APK updates that preserve application data, Device Owner, ADB, authentication and recovery; verify signature compatibility and perform any required installation-specific recovery checks. Do not ask again for routine updates. Destructive, high-risk or security-weakening actions are excluded and require explicit authorization and a verified recovery plan.
- Do not publish, tag releases, merge, perform other deployments, or incur costs without explicit authorization. For pushes, inspect the exact staged content and summarize security and changes.
- Preserve existing behavior and run relevant tests. Record failures, limitations, and manual tests truthfully.
- Maintain CHANGELOG.md and docs/PROJECT_STATUS.md for meaningful milestones. Do not claim release readiness or a verified version without evidence.
- Communicate with the owner in Turkish; use English for technical identifiers and documentation.

## Authoritative visual references

The owner-approved visual targets are the unmodified files under `design/approved/`: `01_Windows_Parent.png`, `02_Android_Parent.png`, `03_iOS_Parent.png`, and `04_Android_Child.png`. Implement real accessible interactive interfaces in this identity; do not use full mockup images as application backgrounds or fabricate live data.
