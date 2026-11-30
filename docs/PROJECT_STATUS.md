## 2026-11-30 — Academy packages and learning dialog

- Integrate 300 discovery cards and 128 packaged illustrations. Grade filtering and shuffled, non-repeating rounds run on the physical tablet. Integrate 439 compatible tests from the 600-test grade-two package; 161 media/timed tests and pedagogical review remain outstanding.
- Seven package task categories were explicitly added to the real family's local task database and appeared on the tablet; family data is not in Git. The learning dialog no longer reopens on the polling cycle after Back. A physical Back test, installation-scoped reboot and offline isolated-fixture recovery passed; the test rule was restored and managed mode resumed.
- Android build and unit tests passed with Java 21. Samsung Knox process termination is a potential licensed capability, not implemented or validated. DNS-only filtering is not complete internet protection. The 0.6.0-alpha release remains unaccepted.
- See `AKADEMI_GELISTIRICI_REHBERI_TR.md` and `DURUM_RAPORU_2026-11-30_TR.md` for details and limits.

## 2026-11-30 — Collapsible quick maintenance

- Present the already enabled passwordless quick-maintenance controls as the same show/hide section used by other settings. The switch changes section visibility only, retains the passwordless-access warning and leaves maintenance authorization and recovery behavior unchanged.
- Java 21 debug build and Android unit tests passed using an isolated build of the committed card library. Installed the signature-compatible update over the Samsung tablet with data preserved. The new control opened, maintenance survived reboot, and offline recovery exited Lock Task and released the isolated fixture. The fixture rule was restored and managed Lock Task resumed; Device Owner and always-on VPN remained configured.

## 2026-11-30 — Contextual discovery visuals and settings sections

- Replace the fixed decorative banner with a compact visual beside the card text on wide screens; on narrow screens it stacks. Ten and twelve counters show exactly ten and twelve objects. Other built-in facts use topic cues. Parent settings groups use switches to show or hide sections without changing device policy.
- Built against the committed discovery library in an isolated checkout, preserving the unfinished separate 300-card work. Android debug build and unit tests passed. Installed over the existing Samsung app with matching signing identity and no data clearing. The current install passed maintenance reboot and offline isolated-fixture recovery. The fixture rule was restored and managed Lock Task restarted.
- The child card layout was visually verified on the physical tablet. Password-protected settings switches were not exercised on-device. The existing DNS-only mandatory web protection limitation remains.

## 2026-11-30 — Illustrated discovery cards and physical installation

- Add an original generated discovery landscape and separate grade 1, 2 and 3 card sets; a verified parent can select the grade and add, edit or remove personal cards. Bundled cards remain packaged resources. General authorization for safe data-preserving routine APK updates is recorded in AGENTS.md.
- Java 21 Android debug build and unit tests passed. Installed the updated signed APK over the previous physical Samsung installation with data preserved. Device Owner, ADB and the parent-authorized always-on VPN package remained present.
- The installed build retained maintenance through reboot; offline recovery exited Lock Task and released the isolated suspension fixture. The fixture policy was restored and managed mode restarted, leaving the separately parent-blocked YouTube package suspended. Card answer reveal and navigation were verified on-device. The parent-authenticated editor and grade selector were not exercised on-device.
- DNS-only mandatory web protection remains guarded; full web filtering and active-session app blocking are not accepted. The artwork is one shared landscape, not a distinct illustration for each card.

## 2026-11-30 — Child discovery cards and parent settings (not deployed)

- Replace the waiting screen slogan with date-aware discovery cards about time, number groups and everyday habits. Cards include a short explanation, a recall prompt and a revealable answer; emoji provide simple visual cues. Parents can add, edit and remove locally stored custom cards after authentication. Built-in cards remain bundled and are not yet editable through the interface.
- Add a password visibility control and group existing parent device, monitoring and pairing controls. No device policy or session authorization logic changed. This is an initial tablet UI improvement, not a completed illustrated content platform or a claim of IQ gains.
- Research: Ophuis-Cox et al., https://doi.org/10.1002/acp.4141; learning recall was studied in an elementary mathematics setting. The research does not establish IQ improvement from these cards.
- Java 21 Android debug build and unit tests passed. Physical installation and runtime UI verification remain outstanding; no new recovery or kiosk behavior is claimed.

## 2026-11-30 — Parent-defined YouTube application rule (physical validation pending)

- Permit only the launchable YouTube package, when explicitly targeted by a parent application rule, in addition to ordinary non-system apps. Essential and unknown preinstalled packages remain exempt; owned restrictions retain existing recovery behavior. Expose YouTube in Windows application selectors independently of web rules.
- Android unit tests, targeted Python tests, Windows frontend build and Windows package build passed. Tablet deployment, rollback and active-session behavior remain unverified; mandatory web-filter protection is unchanged.
- The owner reported youtube.com blocked in Chrome; Chrome was observed on the device and the tablet recorded DNS denials. This is a browser-specific observation, not proof of complete web coverage.

## 2026-11-30 — Physical browser distinction

- The owner opened youtube.com directly in Samsung Internet on the physical tablet. The browser showed a site-unreachable page while tablet event records showed denied www.youtube.com DNS queries. This verifies that single browser attempt, not universal website enforcement.
- An earlier attempt opened the installed YouTube app, which is separately controlled by parent application rules. No personal application rule was changed. Encrypted DNS, direct IP, cached connections, and other browsers or apps remain unverified; the mandatory protection guard is unchanged.

## 2026-11-30 — Physical VPN transition and manual web test

- Installed the updated signed Child APK with existing data preserved. On the Samsung tablet, explicit VPN authorization remained active with web filtering disabled and the family panel synchronized over Wi-Fi; re-enabling filtering changed the running tunnel to DNS-only mode without another Android VPN permission prompt. Lockdown stayed off.
- The final installed build passed maintenance reboot and offline Lock Task / isolated fixture recovery; Device Owner and ADB remained available. The temporary fixture rule was restored.
- During the owner's manual browser test, the tablet recorded denied DNS queries for www.youtube.com and s.youtube.com, while the owner reported that the site opened. DNS-only enforcement is therefore not accepted as a successful website block; the exact bypass path is unconfirmed and mandatory session approval remains guarded. The test ended with authorized filtering and maintenance active for continued manual inspection.

## 2026-11-30 — VPN idle-to-filter transition

- Fix mode changes while Android keeps the always-on VPN service bound: reconfigure the tunnel within the running service, and prevent an old DNS reader from overwriting the new service state.
- On the physical Samsung tablet, parent-authorized idle VPN and local family Wi-Fi synchronization worked with filtering off. Re-enabling filtering switched to DNS-only mode without another Android VPN permission prompt. Lockdown remained off.
- After the updated APK was installed with data preserved, maintenance survived reboot and offline recovery restored Lock Task and the isolated test fixture. Device Owner and ADB remained available. Full web filtering remains unverified and the mandatory protection guard remains active.

## 2026-11-30 — Separate VPN authorization from filtering (not deployed)

- Add an independently revocable parent VPN authorization preference; preserve it across partial profile edits. The Child VPN can establish an idle mode without routes or DNS interception when filtering is disabled. Explicit revocation clears the owned always-on configuration; lockdown remains disabled. Legacy parent settings remain compatible.
- Mandatory DNS-only filtering remains unavailable for normal session approval: encrypted DNS, direct IP and cached connections are not reliably enforced. This change does not claim complete filtering.
- Targeted parent tests, Android build and unit tests, and the Windows frontend build passed. Idle-mode networking and policy changes were not deployed or validated on the physical tablet. The browser launch for the requested real website test was rejected by the automatic policy review; the previous filtering preference and managed state were restored.

## 2026-11-30 — Physical always-on VPN permission test

- On Samsung SM-X230, with parent-authorized web filtering temporarily enabled, Device Policy Manager recorded AtlasKid as always-on VPN with lockdown disabled. The DNS-only service ran while managed kiosk was locked, in maintenance, after reboot and after reinstalling the same signed APK over existing data. Local family synchronization continued.
- For the final installation, maintenance survived reboot and offline recovery exited Lock Task and released only the isolated fixture; both installation-bound recovery evidence flags were observed. Device Owner and ADB remained available.
- Restored the isolated fixture rule and previous disabled filtering preference; restored managed kiosk. Disabling filtering intentionally clears the always-on package, and the device then reports VPN permission missing: persistent permission while filtering is off is not established. Mandatory DNS filtering remains unavailable for session approval; no full internet protection is claimed. This does not constitute final 0.6.0-alpha acceptance.

## 2026-11-30 — Always-on VPN groundwork (not deployed)

- Add a single deterministic Android always-on entry point, persistent parent-policy configuration without VPN lockdown, and temporary restoration of the existing VPN configuration restriction. Keep unrelated always-on VPN packages untouched.
- The existing domain tunnel is DNS-only and cannot enforce required web filtering against encrypted DNS, direct IP or cached connections. Mandatory web filtering therefore reports protection unavailable and prevents or interrupts a managed child session rather than claiming full protection. The existing full internet sink remains separate.
- Android debug build and 32 unit tests and targeted parent protocol tests passed. Always-on behavior on a Device Owner device, reboot/update persistence, browser enforcement and recovery are not verified. This work is incomplete and must not be deployed as a finished web filter.

## 2026-11-30 — Academy English and visible location request (partial)

- Expose the existing English vocabulary exercise in the default Academy catalog, preserving per-family overrides; add original pictograms and avoid repeating words within one test.
- Show a visible location request above other apps when the user has granted overlay permission; location sharing remains an explicit decision, with the existing notification as fallback.
- Targeted learning tests and the full Python suite passed; Android debug build and unit tests passed. Physical device deployment, real location consent and real browser filtering remain unverified. No release acceptance is claimed.

## 2026-11-30 — UAT rule saving and task visibility

- Limit Windows rule-editor submissions to fields accepted by the parent API, preserving stored metadata on updates. Include per-task latest attempt status in the authenticated child catalog so pending review no longer hides unrelated activities.
- Targeted tests and Java 21 builds verify the changes; physical deployment and recovery verification are reported separately. Existing parent-defined policies, the verified baseline and centralized approval safeguards remain unchanged.

## 2026-11-30 — UAT correction: question navigation and recorded answers (partial)

- Child assigned quizzes show numbered navigation, completion progress, previous/next controls and review marks; unanswered questions can be submitted and are graded incorrect. Submitted results include the actual answer and correct answer after submission.
- Authenticated Parent task responses and Windows management expose recorded question-level history; each family is restricted to its own device. Both Parent interfaces display stored responses. Physical-book declarations remain separate and never claim comprehension.
- Targeted Python tests, Windows frontend build and Java 21 Android Kotlin compilation passed. Physical installation and end-to-end UAT remain outstanding, as do assessment modes, full task content, location, web filtering and approved visual acceptance. The 0.6.0-alpha release remains unaccepted.

## 2026-11-30 — UAT correction: distinguish reading activities (partial)

- The Windows and Android Parent task editors distinguish a tablet comprehension activity from physical-book reading. Physical books require parent review; a comprehension task can use parent or automatic evaluation. Existing reading tasks without a content type retain their prior behavior.
- Validate comprehension thresholds for both review modes and reject automatic approval of physical-book declarations. Regression coverage checks task creation, actual questions, review and one reward.
- All Python tests passed using the existing isolated cryptography dependency; Windows frontend build and Android Parent Kotlin compilation with Java 21 succeeded. No APK was installed and no physical UAT was performed for this correction. Other requested UAT corrections and complete end-to-end testing remain open; 0.6.0-alpha remains unaccepted.

## 2026-11-29 — manual test handoff

- On the physical `99aaae6` Child installation, both maintenance reboot and offline fixture recovery evidence are now recorded. The isolated test rule was disabled, existing family rules preserved, and Device Owner and ADB retained. Managed mode was restored and the shared approval check returned no blockers; the tablet subsequently entered authorized maintenance again, so approval remains blocked until managed mode is restored.
- Family profile limits and permitted hours were preserved; VPN permission is currently required for web filtering. Parent-operated procedures, screenshots' UI terminology and remaining verification limits are documented in `KULLANIM_VE_TEST_KILAVUZU_TR.md`.

## 2026-11-29 — consistent in-app and desktop branding

- The Child setup, waiting and active-session headers use the canonical generated application icon. The updated debug APK was installed with compatible signing on the physical tablet and the running header was visually verified. A matching Windows desktop application shortcut was created separately from the project folder.
- Child Java 21 debug build and 29 JVM tests passed; Device Owner and ADB are retained, and maintenance survived reboot. The new installation's offline fixture evidence is still missing because an active family YouTube rule was preserved; the central approval guard remains in force. The tablet remains in maintenance and no personal app restriction was applied for this check.

## 2026-11-29 — unified application icon

- The owner-reference-based A-and-star mark in `design/brand/atlas-icon.svg` is now the common application icon source. Android Child and Parent launcher assets, Windows executable/tray/frontend assets, and the iOS icon catalog are generated from it. Keep future copies synchronized using the documented generator.
- Java 21 debug builds succeeded, with 29 Child JVM tests and 176 Python tests passing. Both Android APKs were installed in place with matching signatures on the physical Samsung and existing Parent emulator. The physical Child's new installation passed maintenance reboot and offline isolated-fixture recovery; the temporary fixture restriction was disabled, Device Owner and ADB remained available, and the shared approval check returned no blockers after restoring managed mode. The new Windows application was packaged and opened on the existing family. iOS compilation remains unverified without macOS/Xcode.
- This milestone does not accept 0.6.0-alpha.

## 2026-11-29 — call return navigation

- On an approved session, calls use a separate temporary task so finishing a call returns Android to the previously foreground app. If the approved session expires, the controlled Child screen is restored instead. Isolated emulator testing resumed Android Settings after ending the call; real Samsung behavior and recovery evidence for this new installation remain unverified.

## 2026-11-29 — optional visible direct call candidate

- Add disabled-by-default parent-controlled direct family calls while preserving the normal explicit-acceptance path, secure signaling, system permissions, visible call screen and end control. The call screen announces capture before opening the camera or microphone. A locked or sleeping device, parent maintenance or missing runtime grant prevents automatic start; system activity-launch restrictions may still require opening the notification.
- Scoped backend tests and isolated simulated-media WebRTC test passed. This candidate has not been installed or physically verified on the Samsung; installation invalidates recovery evidence and requires the established recovery procedure. Previous Windows firewall rules now permit the running panel and the tablet has reported over Wi-Fi, but USB ADB was absent at the last check.

## 2026-11-29 — Safety Center controls and daily limit candidate

- Add shared per-family audio/video/location enable switches and expose them in Windows. Disabling a switch ends affected calls or cancels the location request and clears the cached fix. Child acceptance remains mandatory.
- Child-side persisted total recreational accounting now limits manual grants and learning rewards against the same parent-configured daily limit, including offline active time. Istanbul-day boundaries, unknown-history fail-closed migration, clock drift and interrupted reboots have targeted coverage. The server rejects managed approvals when the upgraded tablet has no authenticated daily budget.
- Isolated Android tests verified the reward path, parent approval and offline active-session expiry; Java unit tests, Python regression tests and Java 21 debug build passed. The physical device and actual multi-parent concurrent workflows have not yet been validated with this candidate. The current installation's security-recovery evidence will be invalidated by an update and must be reverified; 0.6.0-alpha remains unaccepted.

## 2026-11-29 — English vocabulary expansion

- Added three-band original English/Turkish vocabulary questions with server-side answer keys and parent configuration. Automated tests cover choices, answer correctness, variety, submission and legacy manual tasks. English remains incomplete: listening, pronunciation, image matching and the requested full curriculum are outstanding.

## 2026-11-29 — partial learning and Android Parent implementation

- Added authenticated device-scoped mobile learning task review, task configuration, time zone and real learning/usage reporting; procedural mathematics covers six skills at three bands. Source and test results are tracked in the milestone commit.
- This is not full Academy, daily total-limit enforcement, live location or voice/video communication. The full 0.6.0-alpha release remains unaccepted. No physical Child APK replacement is required for this server-side question expansion; the existing signed question protocol is preserved.

## 2026-11-29 — physical recovery for 5b07177

- Updated the Samsung in place with matching signing key and preserved Device Owner and app data. Parent started maintenance, rebooted successfully with maintenance preserved, then enabled managed mode with only the dedicated fixture rule active. With no default network, parent-authenticated maintenance changed Lock Task from LOCKED to NONE and unsuspended the fixture. Both installation-scoped recovery evidence flags were recorded. The temporary fixture rule was disabled and its removal confirmed on the tablet; Wi-Fi was restored. No real-family approval or screen-time command was automated.
- After the parent re-enabled managed mode, the tablet reported LOCKED, maintenance off, both recovery evidence flags true, no runtime error, and no shared approval-readiness blockers. The isolated fixture remained unsuspended and its temporary policy disabled. Windows and Android Parent were running. No real-family approval or time command was automated; the owner-reported historical lifecycle remains distinct from this recovery test.

## 2026-11-29 — lifecycle observability work in progress

- Added a private SQLite event outbox with legacy migration, idempotent IDs, 100-event upload pages, and deletion only after acknowledgement. The server stores optional device-reported version/protocol metadata separately and presents recent lifecycle events without payloads. Old events remain readable with verification unavailable.
- Added request, learning, OS lock-task callback, maintenance, recovery and extension events; expiry no longer produces two identical TIME_EXPIRED records. Windows has a real event timeline and 7/30 recorded-day selector; authenticated Android/iOS Parent source can request the same device-scoped timeline.
- Android Parent displays the selected tablet’s last reported battery, network and measurement time, and explicitly labels location and calls unavailable.
- Added three original offline reading-comprehension passages with supportive feedback and no screen-time grant; offline results are not yet synchronized to learning history.
- Owner reports the complete physical lifecycle; its missing historical start/expiry evidence was not reconstructed. New recording has been tested on an isolated emulator, not yet verified through a physical lifecycle after this change. State changes and event insertion are separate persistence operations, so process termination between them can still lose a transition; durable storage and deduplication do not eliminate that window.
- Earlier `Can't lock due to auth`: static inspection identifies the relevant boundaries as Android DevicePolicyManager allowlisting and lock-task entry; no conclusive cause or fix has been established. Do not infer it from the separately corrected delayed lock confirmation. No new physical policy action was performed.
- This is incremental development, not completed four-platform redesign, full academy, Safety Center or acceptance of 0.6.0-alpha. iOS source has not been built on Xcode. The PC preview must be rebuilt and restarted before mobile analytics is available; the existing physical tablet has not received this source.

# Project status

## 2026-11-29 — internet filtering deferral

- Parent profile can explicitly disable web filtering without deleting rules; older profiles retain filtering by default. Shared approval and automatic reward resumption remain fail-closed until the tablet acknowledges the setting. When filtering is enabled, VPN protection is still required and the existing Android VPN conflict is not resolved.
- The signed Child update is installed without clearing data on the Samsung and reported the disabled-filter status. Device Owner, ADB and reboot-persistent maintenance were verified. Offline recovery evidence for this installation is still missing: the kiosk entered briefly then returned to maintenance before the isolated fixture could be confirmed suspended. The fixture rule was returned to disabled. Do not bypass the approval guard or claim physical UAT-11–14 passed. Windows and Android Parent were opened for the existing family; 0.6.0-alpha remains unaccepted.

## Integration delivery progress — 2026-11-29

- The current physical Child installation revalidated both maintenance across reboot and offline parent recovery with the isolated fixture; the fixture rule was removed and Device Owner/ADB retained. The installed APK hash is `fe6954c3a8c098497473d348565759ab89d60d1600c8981d9d964cbe2245e976`. The parent later reported completing the lifecycle, but recorded session-start and expiration events for this installation were not found; this report is not independent verification of the full cycle.
- Windows adds password-authorized, expiring parent pairing QR and copyable payload; Android Parent accepts scanning or paste without typing the fingerprint. Certificate pinning remains in place. QR creation, password rejection and one-time redemption were tested against isolated local data; scanning on a camera and end-to-end new pairing have not been tested. The existing real-family pairing is preserved.
- iOS source accepts the same copyable pairing payload, but no native compile or runtime is claimed. Owner visual approval and complete 0.6.0-alpha acceptance remain outstanding.

## Current integration update — 2026-11-29

- The physical tablet later reported `IllegalStateException: Android kilitli görev durumunu henüz doğrulamadı` and rolled back managed mode; Android logs show Lock Task startup during the transition. Source now waits up to five seconds for OS confirmation, retains a restart-safe entry marker, and rolls back if confirmation fails. The earlier distinct authorization error has not been diagnosed as resolved.
- Java 21 child unit tests and debug build passed; a dedicated isolated owner-emulator test confirmed entry, repeat entry and recovery. The matching-signed updated APK was installed in place on the Samsung, retaining Device Owner. Installation invalidates the prior installation-scoped recovery evidence: reboot and offline fixture recovery must be verified for the new installation before managed approvals. Do not claim the physical fix or full lifecycle is verified yet.
- Android Parent was updated in place on the existing emulator and shows the actual tablet first; it refreshes status and prevents stale/non-pending decisions at the interface, with the backend guard retained. iOS source gained recorded device status and polling but remains uncompiled and untested on iOS.
- The Windows connected-management build is running against the existing family store. Windows UI screenshot inspection was rejected by the Computer Use automatic approval system; no screenshot or visual acceptance is claimed.

## Windows connected management preview — 2026-11-29

- The new frontend includes separate views for recorded usage, task rewards, safety status, profile and explicit application/site rules. It supports light and dark palettes and displays unavailable measurements without invented data. Actions are scoped to the selected tablet and use the existing family store and bridge. Cross-device and explicit-write behavior have targeted regression coverage.
- This is partial migration: pairing, account recovery, full learning configuration, advanced policies, accessibility review, complete visual matching and four-platform acceptance remain outstanding. The production physical lifecycle has not been exercised with real-family approval or timer commands.

## Physical verification update — 2026-11-29

- Authorized USB ADB returned. The matching-signed a1bcec0 debug APK was installed in place on the SM-X230 without clearing app data; Android reports 0.5.14-design.1 (20). After a parent-authorized maintenance reboot, the installation-scoped `maintenance_reboot` evidence was true, maintenance was active, Lock Task was NONE, and Device Owner and ADB remained available.
- An earlier managed-mode entry reported `startLockTaskMode: Can't lock due to auth` and rolled back. A subsequent parent-initiated entry on the installed candidate reached LOCKED; its earlier failure cause and recurrence are not established. A time-limited policy targeted only the dedicated fixture. With the fixture suspended and no active default network, parent-authenticated maintenance changed Lock Task to NONE, foregrounded the Samsung launcher, restored the fixture, retained Device Owner and ADB, and recorded installation-scoped `offline_fixture_recovery=true`. The named AtlasKid user restrictions inspected were cleared. The temporary fixture rule was removed, and Wi-Fi restored. Other applications and personal files were not exhaustively inventoried.
- Shared backend approval now also rejects an enrolled owner reporting managed mode off, active maintenance, or a kiosk-entry runtime error, rather than interpreting a failed rollback as a normal unmanaged approval. The user must perform real-family approval and time operations personally. No such operation was automated.
- The Windows candidate containing the shared approval correction is running against the existing family store; 131 Python tests passed. Android recovery evidence is tied to the installed APK and still relies on a dedicated development test fixture; it is not a final production enrollment design. The parent-driven session lifecycle, expiration, and complete 0.6.0-alpha release criteria remain unverified; 0.6.0-alpha remains unaccepted.
- After cleanup, the parent re-entered managed mode: the physical tablet reported LOCKED, Device Owner available, maintenance off, no runtime error, background monitoring available and both recovery evidence flags true. The shared readiness function returned no blockers for this fresh report. The fixture remained unsuspended; no request or command was pending. Windows Parent and Android Parent were open for the owner to initiate real tests. Readiness is not evidence that approval, background timing or expiration actually work.

## Managed approval evidence — implementation in progress

- Physical SM-X230 rebooted after the parent initiated 15-minute maintenance. Authenticated tablet synchronization after reboot reported maintenance=true, lock_task=false and no runtime error. This verifies the reported maintenance state on the previously installed APK, not every reboot edge case.
- Following reboot the USB ADB device was unauthorized. After an offline reconnect and ADB server restart it no longer appeared in the ADB device list, although Android USB interface was present in Windows. Windows reported the Samsung ADB interface present, but an interface restart failed with Access is denied; USB ADB recovery and the remaining physical steps are open. Device Owner removal/reset was not attempted.
- Source also gates learning-reward session resumption and managed session termination on the shared safety conditions, and adds a Windows parent-initiated end-session action.
- Source implements shared fail-closed eligibility and installation-scoped evidence for a maintenance reboot and offline Lock Task recovery of the dedicated suspension fixture. Android debug build, JVM and Python tests passed. The implementation is NOT installed on the physical tablet or the running Windows parent; no evidence has been claimed for the new build. The dedicated-fixture requirement is a development acceptance mechanism, not a finalized production provisioning flow.
- Missing: restore authorized USB ADB; install matching-signed builds; verify maintenance reboot on that exact installation; demonstrate offline parent recovery with only the tracked fixture suspended and verify its rollback and user restrictions; confirm Device Owner/ADB and then confirm fresh readiness. Managed approval remains blocked until verified. Android Parent pairing remains intact.

## Tablet-authorized PC password recovery — in progress

- Implemented a short-lived, one-time code issued only to an authenticated paired tablet over pinned HTTPS. The tablet UI exposes issuance after local parent verification; the local PC recovery dialog accepts the code and a new password without clearing family records. The server trusts possession of the paired tablet credential; it cannot independently verify the tablet UI password action.
- Validated invalid tablet tokens, expiry, rate limit, guess limit, and replay in isolated tests. Android debug build and JVM tests passed. Physical installation succeeded in-place with matching certificate; Windows packaging and physical end-to-end password recovery remain to be verified.

## Physical delivery in progress — 2026-11-29

- Maintenance now persists bounded wall-clock deadlines across reboot and reconstructs monotonic remaining time. Clock rollback uses at most the originally authorized duration; repeated clock rollback and reboot can extend it, a limitation until a trusted clock is available. Android unit tests and debug build passed; physical reboot behavior has not been verified.
- Existing and candidate APK signing certificates matched. After the parent entered five-minute maintenance, the data-preserving physical update succeeded. The installed APK hash matches the artifact built at 26b80d2; Android reports 0.5.14-design.1 / versionCode 20. ADB and Device Owner remain active.
- The old version's authenticated maintenance exit released lock task, cleared the observed install/app-control/add-user/create-window/VPN restrictions, and restored the dedicated suspension fixture. On the updated build, 5/15/30-minute choices were visible and 15-minute maintenance started. Following parent verification, Lock Task entered LOCKED and maintenance returned it to NONE with Samsung launcher, owner and ADB intact; the fixture remained unsuspended throughout this second lock/recovery. Relevant observed user restrictions cleared and live status reported no runtime error. This does not verify newly suspended fixture rollback on the updated build, all personal apps, complete offline isolation, physical reboot persistence, or the parent-approved session lifecycle. Managed approval stays blocked.

## Kiosk safety correction in progress — 2026-11-29

- Shared Bridge approval and open_device paths now reject stale, unknown and managed state; Android Parent and direct API use the same decision function. Managed approval remains blocked until device-scoped safety evidence and physical lifecycle verification exist.
- Child source separates lock task from explicit app restrictions, exempts enabled accessibility services and rolls back only tracked suspensions. Parent maintenance offers 5, 15 and 30 minutes, and the authenticated managed-mode control allows explicit early re-entry. Maintenance still ends on reboot.
- An isolated Android emulator with Device Owner entered Lock Task; one dedicated fixture was suspended and then restored, listed user restrictions cleared, maintenance stayed active and owner survived. This does not prove physical OEM behavior, full navigation, network independence or all personal-app safety. Physical tablet has not received the new build. No real-family parental command sent.
- 0.6.0-alpha remains unaccepted. Android Parent remains unpaired; do not treat old running executables as including source changes until rebuilt and restarted.

## Physical maintenance recovery observation — 2026-11-29

- Parent authenticated on the tablet. With Wi-Fi disabled, the maintenance action released lock task (LOCKED to NONE), showed the Samsung launcher and retained Device Owner. Wi-Fi was restored; live authenticated synchronization resumed with maintenance active and no reported runtime error.
- The Windows preview guards managed approval locally; the separate Android Parent decision endpoint calls Bridge.decide directly and does not enforce the same managed-mode guard. Keep Android Parent unpaired until this is corrected and verified.
- Full offline isolation and complete restoration of every policy or suspended package were not independently verified. Maintenance expires after five minutes. PolicyRuntime currently targets all launchable user-installed packages while not in CHILD_ACTIVE, which conflicts with the owner's instruction to leave personal apps untouched. Managed approval remains blocked until that risk and full recovery are resolved. No lifecycle acceptance or automatic family approval/rejection/time command. Android Parent remains unpaired.

## Windows preview update — 2026-11-29

- New Windows frontend displays recorded learning analytics and edits existing task reward minutes and enabled state through the existing family reward engine. Isolated tests do not send real-family commands.
- Physical tablet reports Device Owner and active Android lock task. Active-policy offline recovery and the complete managed lifecycle remain unverified; approval guard is unchanged. Android Parent is not yet paired to the real family. Other advanced operations still depend on the legacy interface. 0.6.0-alpha is not accepted.

## Integrated preview development — 2026-11-29

- IMPLEMENTED: Android Child 0.5.12-alpha adds Academy access from the parent-waiting screen, hints/explanations and offline, unrewarded addition practice. Parent session and reward authorization remain server-controlled.
- IMPLEMENTED: battery, charging and network type sent from Android, validated on authenticated sync; Windows shows only recently reported data. Emulated Android reported battery 100%, charging false and no active network; end-to-end physical transmission remains unverified.
- IMPLEMENTED: skill-level recorded quiz accuracy and an explicitly estimated start-to-submission duration, including breaks; older tasks have no duration.
- VERIFIED: 107 Python tests passed; Java 21 debug Android build and JVM tests passed; Windows onedir executable launched successfully using a separate, empty LOCALAPPDATA test location.
- WINDOWS PREVIEW: new executable stores data under %LOCALAPPDATA%/AtlasKid and does not import or overwrite source-run family data. First-run HTTPS certificate generation still requires Git for Windows OpenSSL at its existing hard-coded path. Full paired-device behavior remains unverified for this package.
- NOT RELEASED: 0.6.0-alpha acceptance remains unmet. No physical tablet update, restrictive kiosk test, Android Parent app, iOS API integration, consent-based calls/location, full visual redesign, dark mode or production rollout occurred.

## Academy and reward calendar milestone — 2026-11-29

- IMPLEMENTED: Android Child Academy reading passage, five comprehension questions, choice UI, question-level feedback and recorded progress. Default reward approval remains with the parent; supported automatic grading is explicitly configurable. Existing server-side arithmetic engine is retained.
- IMPLEMENTED: per-device IANA reward time zone with Europe/Istanbul default, parent editor, issue-time accounting, pending-reward cap checks and backward-clock guard. The UTC default from the previous milestone is superseded. Invalid IANA IDs are rejected; Windows requires tzdata.
- VERIFIED: 94 Python tests; Android Java 21 debug build and JVM tests. Isolated emulator fixture used example data to verify that the actual Academy composable renders, accepts a selection and displays feedback and pending-review state. This was not a real network, physical-device or kiosk test.
- SOURCE ONLY: SwiftUI iOS Parent prototype displays disconnected/unavailable state; no Xcode project, network or build validation is included. Android Parent APK and its emulator release test are not implemented.
- OPEN: actual before/after redesign of Android and Windows, dark mode, learning history and grade adaptation, physical end-to-end Academy and screen-time enforcement, online/offline synchronization, battery/network telemetry, location and consent-based calls. Existing managed-mode kiosk risk remains unresolved; no restrictive policy was activated.

## Product milestone — 2026-11-29

- IMPLEMENTED: Windows Safety Center displays the latest authenticated tablet report with offline and unknown states, and Turkish/English labels. Battery, charging, location and calls are explicitly unavailable or not reported; no new sensors or permissions are used.
- IMPLEMENTED: Per-task daily reward limit is editable in Windows and enforced again at approval or automatic issuance. New reward timestamps support the UTC-day limit; legacy entries retain their attempt-date fallback.
- VERIFIED: Python tests passed in the isolated source copy; native Windows UI preview rendered with clearly labeled example data. This milestone does not include physical-device or mobile builds.
- OPEN: Android Parent and iOS Parent product applications, live calls, authorized location sharing, dark mode and complete store compliance are not implemented or verified by this milestone. Existing managed-mode policy can affect personal apps and remains a blocker for physical kiosk use.

Updated: 2026-11-29. Android Child 0.5.10-alpha (versionCode 16) is installed on the SM-X230 using the matching debug signing certificate. Java 21 debug and instrumentation builds and 14 JVM tests passed. Physical recovery smoke testing passed with no active restrictions: a pending recovery blocked a new kiosk entry and reconciliation cleared the marker; Device Owner remained active, lock task NONE.

- Recovery and maintenance now persist a pending marker before cleanup and retain it after a failure, so later Activity reconciliation retries; new kiosk entry refuses to proceed while the marker exists. This is not evidence that Android actually reverses active lock task, user restrictions or app suspensions.
- BLOCKED: active-policy recovery has not been verified. The master directive requires a controlled, verified recovery path before restrictive policies are enabled. No restrictive kiosk, Device Owner removal, reset or account deletion was performed.

## Earlier baseline (0.5.9-alpha)

Updated: 2026-11-29. Android Child 0.5.9-alpha (versionCode 15) installed on the SM-X230, with matching debug signing certificate. Java 21 debug and instrumentation builds and 14 JVM tests passed. Device Owner remains present; lock task is NONE.

- PASSED with no restrictive policy enabled on the physical tablet: the recovery API completed and an artificial interrupted-entry marker was detected and cleared on reconciliation. This does not verify restoration of actual restrictions or suspended packages.
- IMPLEMENTED: kiosk entry records an in-progress marker before policy mutation; on a later Activity reconciliation an unfinished entry triggers best-effort rollback. If rollback fails, the marker remains for a future retry and the error is recorded. A failed entry reports rollback failure instead of silently suppressing it.
- BLOCKED: managed lock task remains off. The recovery path has not been verified with the actual active restrictions or suspended packages, as required before applying restrictive policies. No Device Owner removal, reset or account deletion was performed.

## Earlier baseline (0.5.8-alpha)

Updated: 2026-11-29. Android Child 0.5.8-alpha (versionCode 14) is installed on the SM-X230. The Java 21 debug build and 14 JVM tests passed; 85 Python tests passed. Device Owner remains active and lock task NONE.

- PARTIAL on the separate AtlasTablet emulator: an isolated `com.atlaskid.expiryfixture` build, with no Device Owner and no real parent paired, tested service-driven expiry. The first run failed after state returned to WAITING_FOR_PARENT; the cause is not established. Four subsequent runs passed, reaching TIME_EXPIRED with zero remaining time. This does not establish actual offline network isolation, background navigation, reboot behavior or production-device expiry. The existing emulator Child app and its data were not modified by the fixture.

- PASSED in standard mode on the physical tablet: an already approved session remained CHILD_ACTIVE without any default network for approximately 39 seconds and its budget decreased by approximately 39 seconds. After Wi-Fi was restored, a fresh synchronization with the Windows panel was observed.
- The session continues offline using elapsed realtime; issuing a new approval still requires a live parent connection. During an outage, the parent cannot send new remote actions until the connection returns.
- NOT VERIFIED: session expiry while offline or in the background, process termination, reboot, long outages, wall-clock changes and managed-mode recovery with active restrictions. No claim of kiosk enforcement in standard mode.

## Earlier baseline (0.5.7-alpha)

Updated: 2026-11-29. Android Child 0.5.7-alpha (versionCode 13) is installed on the SM-X230. Java 21 debug build and 13 JVM tests passed. Device Owner was retained and lock task remained NONE.

- PASSED on the physical tablet in standard mode: a new parent approval moved AtlasKid behind the Samsung launcher; the session remained CHILD_ACTIVE and its timer decreased in the background. Reopening AtlasKid through its launcher intent worked; pressing Home during the active session returned to the Samsung launcher despite AtlasKid being the device's default HOME handler. Back also left AtlasKid. These tests did not change the user's default launcher setting.
- LIMITATIONS: this does not verify managed mode, policy enforcement or active-policy recovery. Return to the request screen on expiry while the app is backgrounded, reliable offline sessions, process termination, reboot and multiple launchers still need separate tests. Standard mode cannot enforce kiosk restrictions.

## Earlier baseline (0.5.6-alpha)

Updated: 2026-11-29. Android Child 0.5.6-alpha (versionCode 12) was installed with the same signing certificate; Device Owner was retained and lock task remained NONE. Android debug build and 13 JVM tests passed with JDK 21; 85 Python tests passed.

- PASSED on the physical tablet and existing Windows panel: an approval request was sent, rejected and cleared; a new request was then approved, the tablet entered CHILD_ACTIVE, and remaining time decreased over four seconds. This was tested with managed mode off.
- FIXED: approval request timestamp and expiry now derive from the same clock reading; previously, two reads could produce an expiry outside the protocol limit. One earlier real request received HTTP 400; the exact cause of that particular response was not captured and is not claimed as proven.
- FIXED AND VERIFIED: old command results no longer hide pending-request or offline notices in the parent panel. After a restart, a real pending request was displayed despite an earlier result. The pause action stopped the session but correctly reported that managed mode is required for Android navigation restriction; a subsequent request was approved.
- STILL NOT VERIFIED: rollback of active managed restrictions or suspended apps, active-lock-task recovery, QR pairing, and store-readiness compliance. Do not enable restrictive mode without the verified recovery plan.

## Earlier baseline (0.5.5-alpha)

Updated: 2026-11-29. Android Child 0.5.5-alpha (versionCode 11) was installed on the physical SM-X230 after checking signature compatibility. Device Owner remained present and lock task NONE. Java 21 built the debug and instrumentation APKs; 13 Android JVM tests passed, including two recovery-step tests. The bounded recovery API smoke test passed with managed mode off. A recovery action that returns false while restoring the status bar now causes an error while subsequent recovery actions are still attempted.

- PASSED: tablet's stored most recent synchronization timestamp was one second old during the connection check; the existing Windows panel process and TCP listener were running. This is not an end-to-end approval, rejection or QR pairing test.
- STILL NOT VERIFIED: rollback of active managed restrictions or suspended applications, recovery during active lock task, and end-to-end approval on this build. Do not enable restrictive mode without the required verified recovery plan.

## Earlier baseline (0.5.4-alpha)

Updated: 2026-11-29. Android Child 0.5.4-alpha (versionCode 10) was installed on the physical SM-X230 after checking that its signing certificate matches the previous installed APK. Device Owner remained active and lock task NONE. The Android Parent AVD AtlasKid_Android_Parent booted on API 36, x86_64, with a 16384-byte page size; no parent app has been verified on it. At baseline, the local branch was five commits ahead of the remote, whose read-only SHA was f7b3d5f8e62dd74aebc5aa6253d4fd2e9774f62e. No tags were listed locally.

- PASSED: 38 unittest tests and 83 pytest tests on an isolated Git snapshot; Android debug build and 11 JVM tests completed with JDK 21. The Android Studio JDK 25 is incompatible with this Gradle 8.7 build. Build also warns that the Android Gradle plugin was tested only through API 34.
- PASSED on the physical tablet, with managed mode off: a bounded instrumentation test invoked recovery, observed success, and verified Device Owner retained and lock task NONE. The revised test waits for the Activity lifecycle rather than indefinitely waiting for UI idle. This does not test parent authentication, offline operation, or recovery from active restrictions.
- PASSED on the physical tablet with managed mode off: the parent authenticated in the app, Wi-Fi was temporarily disabled and no default network was reported, and the recovery button returned SUCCESS; Wi-Fi was re-enabled. This establishes only the unrestricted offline UI path, not reversal of active policies or app suspensions.
- FIXED AND INSTALLED, RESTRICTIVE-MODE ACCEPTANCE PENDING: the previous status and changelog incorrectly implied that safe boot, factory reset, date/time and account restrictions were removed from policy application. They remained in the primary source and installed version 0.5.3-alpha. The 0.5.4-alpha source fix removes their application; cleanup retains the ability to clear old restrictions.
- BLOCKED: do not enable restrictive managed mode until recovery from the actual intended policies and package suspensions is verified under a controlled plan. Earlier instrumentation crashed due to an Activity context cast (fixed in source) and its idle wait subsequently hung, including with the Activity in the foreground. A lifecycle-based test completes, but the precise cause of the earlier hang is unconfirmed.
- NOT RUN: active-lock-task and active-policy recovery, QR pairing on the physical tablet, Android Parent application testing, iOS builds and final store compliance. Previous HTTPS approval tests predate the current installed build.

## Earlier observations (historical, not current acceptance)

Source and development tablet at that time: 0.5.1-alpha, versionCode 7. Device Owner and test-only admin remained active; lock task was NONE after update.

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


## Product delivery preview — 0.5.13 / 0.1.0-dev

Physical Child debug update and existing-server communication verified. Android Parent and parent API validated against an isolated emulator fixture; Windows preview startup passed. iOS source is uncompiled. Full physical kiosk/recovery lifecycle, packaged server physical pairing and full visual redesign remain outstanding. 0.6.0-alpha is not accepted. See release-manifest.json and CHANGELOG.md.


## Atlas design work in progress

Design branch from 5a08f3b. Android parent and child preview APKs built; parent installed on its emulator, child installed on a separate emulator. Windows preview package startup tested in an isolated profile. SwiftUI has not been built. Screenshots cover only unpaired parent and offline child Academy. Full redesign, dark mode coverage, localized screens and visual acceptance are outstanding. 0.6.0-alpha remains unaccepted.


## Approved design direction — initial implementation

Owner-approved reference images are in design/approved. See design/ASSET_ORIGINS.md and design/tokens/design-tokens.json. Android Child 0.5.14-design.1 is installed on the physical tablet; Device Owner remains and lock task is NONE. Android Parent 0.1.1-design.1 is installed on the configured API 36 16 KB emulator. New Windows React/WebView2 frontend is read-only and its packaged preview starts; existing Windows Parent remains responsible for live control. SwiftUI is uncompiled. Owner did not pair Android Parent during this session. Physical tablet reported Wi-Fi with a recent sync and no ADB port forwarding, but USB was not physically disconnected. Child emulator had an ANR during startup, then reached Academy after relaunch; cause not established. Full fidelity, full cross-platform design, secure parental commands in the new Windows shell, recovery and end-to-end lifecycle remain unverified. 0.6.0-alpha is not accepted.


## Windows Parent visual integration

The illustrated WebView dashboard now uses the existing secure bridge and supports explicitly requested approval, rejection, setting time and adding 15 minutes. It blocks approval while managed recovery has not been verified. Other management screens retain the existing panel through an on-demand transition; the full approved design remains incomplete. Targeted tests use an isolated bridge; no real-device control was executed by these tests. Do not claim the full physical lifecycle or visual acceptance.
## 2026-11-29 — Safety Center development candidate (incomplete)

- Implemented explicit-consent call signaling and WebRTC clients, one-shot child-consented location collection, and parent interfaces. Camera and microphone do not start on an incoming request. Coordinates are held in memory only; external map opening is separately disclosed. Server and peers require the existing paired-device and pinned HTTPS path; media uses WebRTC encryption.
- 171 Python tests plus five subtests passed. Java 21 Child and Android Parent debug builds passed; isolated Android Child WebView secure-context smoke passed and an isolated two-browser test transported fake audio and video. No physical audio/video or location result is claimed.
- Child 0.5.15-dev.1 (21) was installed over the existing Samsung installation during parent maintenance. Device Owner and ADB survived; installation-specific offline and reboot recovery evidence must be re-established. Android Parent 0.1.3-dev.1 (5) was installed over its existing emulator data.
- Physical follow-up: maintenance persisted through reboot and reboot evidence was recorded. An authenticated real-family location request reached the physical tablet; the owner accepted and Android Parent received a current fix with accuracy, timestamp and permission metadata. Offline fixture recovery remains unverified on this install, and the approval safety guard remains in place.
- The parent-defined total daily recreational limit is not safely enforced across all grants and offline sessions. Windows native media permissions, Android Parent runtime call, physical device call/location, map provider behavior, and full product acceptance remain unverified. 0.6.0-alpha remains unaccepted.
# 2026-11-29 — VPN/session UAT regression: not resolved

- UAT-05/08c/09–11 reproduce the conflict between `DISALLOW_CONFIG_VPN` and Android VPN authorization. On the physical tablet the VPN was reported available in maintenance, then missing under managed Lock Task; the old `PolicyRuntime.network` invoked `SessionGate.pause` and cleared a pending request. Android AOSP device-policy code revokes regular VPN AppOps when the restriction is enforced, except for the administrator-configured always-on VPN. Both VPN services in the current manifest opt out of always-on support. Exact Samsung implementation has not been independently instrumented.
- Local candidate separates internet-protection failure from parent pause, blocks approval when mandatory protection is not confirmed, and preserves the outstanding request and saved time. Active sessions are restricted with a dedicated reason. It does not yet resolve the Android VPN authorization conflict. Do not deploy this candidate or claim physical UAT acceptance until a safe VPN configuration, service-failure behavior, recovery implications and device tests are verified.
- Validation: 178 Python tests, 30 Android JVM tests and a Java 21 debug build passed. The initial system-Python run lacked the declared `cryptography` dependency; rerun used an isolated copy of the declared version. No physical APK update or real-family approval was performed. Existing Device Owner, ADB, family data and recovery safeguards were left intact. 0.6.0-alpha remains unaccepted.
