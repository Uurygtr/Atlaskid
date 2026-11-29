# Release roadmap

1. Establish a reproducible baseline and protect existing work. In progress: JDK 21 is required by the current Gradle build; current device and emulator have been inspected.
2. Verify parent-authorized recovery, including offline behavior and policy rollback, before a controlled managed lock-task test. Blocked on physical recovery verification.
3. Verify normal Android use after approval and correct session expiry on the physical tablet.
4. Introduce a coherent design system and verify rendered screens.
5. Validate secure LAN pairing, synchronization and PC-independent feasibility; implement Android and iOS parent clients incrementally.
6. Complete Windows parent, supported analytics, communication, security, accessibility and store-readiness work.
7. Produce and review reproducible release artifacts. Publishing requires separate authorization.

Each milestone requires actual test evidence. Platform clients, policies and release readiness must not be inferred from this roadmap.
