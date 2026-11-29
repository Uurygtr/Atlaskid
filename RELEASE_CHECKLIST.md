# AtlasKid 0.6.0-alpha release checklist

- [x] Preserve physical Device Owner, ADB, app data and family credentials during the current debug update.
- [x] Verify parent-authenticated offline recovery of the isolated fixture and maintenance across reboot on the current Child installation.
- [x] Run Python regressions and Android Child JVM tests; build the Android debug components with Java 21.
- [x] Start the Windows preview and Android Parent emulator against the existing family.
- [ ] Independently verify the complete real-family learning, approval, background timer, expiry and re-lock lifecycle; the owner reports completion but matching recorded session-start/expiry events have not been found.
- [ ] Resolve or confidently exclude the separate previously observed Android Lock Task authorization error.
- [ ] Complete all Windows management migration and verify QR scanning/new parent pairing on real devices.
- [ ] Finish and obtain owner approval for all four approved visual designs, light/dark screenshots and accessibility.
- [ ] Compile and run iOS on macOS/Xcode and complete native store compliance review.
- [ ] Replace fixture-dependent recovery attestation with a production-ready provisioning and verification design.
- [ ] Obtain the owner's explicit functional and visual release acceptance. Do not publish the current debug/unsigned artifacts.
