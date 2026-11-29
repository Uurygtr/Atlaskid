# Isolated session expiry fixture

`ExpiryFixtureTest` is intentionally guarded: it refuses to run unless the target package is `com.atlaskid.expiryfixture` and is not a Device Owner. It writes synthetic session state in that package's own sandbox and stops its test service afterwards. Never point it at the physical tablet or replace the installed production Child package.

To reproduce, use an isolated source copy, not the primary checkout. In that copy only, change the debug application's `applicationId` to `com.atlaskid.expiryfixture`. Build the debug and Android test APKs with JDK 21 and install both on the explicitly identified `AtlasTablet` emulator. Invoke the `com.atlaskid.app.ExpiryFixtureTest` instrumentation in the fixture's `.test` package. This temporary package ID is not a production application ID change. Do not clear or uninstall any existing app or data to make the test run.

The test sets a two-second approved session with no parent paired and checks that the foreground service reaches `TIME_EXPIRED` and zero time. It does not verify that the network is physically disconnected, that Android brings an Activity to the foreground, that an actual parent approved the session, or recovery under managed policy. Emulator boot events can affect session state; treat failures as evidence to investigate, not as passes.
