# Manual testing: next steps

Device state observed on 2026-11-29: Samsung SM-X230, Android 16, AtlasKid device owner, versionCode 4, lock task NONE. This is a snapshot, not a guarantee of the current state.

1. Confirm ADB access, device owner, installed version, parent credentials, and panel connectivity without changing device policies.
2. Verify the parent and offline recovery procedures before testing restrictive mode. Maintenance code exists but has not been proven to reverse every policy. Stop if recovery cannot be demonstrated safely.
3. Test pairing, request, rejection, approval, timer, connection loss and resynchronization, recording actual device and panel observations. Do not treat a queued command as success.
4. Only after a recovery plan is verified and explicitly authorized, use the existing device-owner acceptance checklist for restrictive tests. Never reset, remove accounts, remove ownership, or disable ADB without explicit authorization.
5. A rebuilt APK after the font change has not been installed. The installed build remains versionCode 4; record the exact build used in each test.
