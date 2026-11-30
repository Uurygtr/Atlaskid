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

## 2026-11-30 — Physical YouTube application rule and recovery

- Installed the signed Child APK over the existing installation with application data preserved. Device Owner and ADB remained available.
- On the Samsung tablet the explicitly parent-defined YouTube application rule suspended the installed YouTube package in managed Lock Task mode. Offline parent maintenance exited Lock Task and released both YouTube and the isolated test fixture; maintenance survived reboot. The isolated fixture rule was restored and the parent-defined YouTube rule retained.
- This does not establish application blocking during an approved session: mandatory web protection remains guarded because the DNS-only filter does not establish complete coverage. No approval guard was bypassed and filtering was not disabled. Browser tests and final product acceptance remain separate.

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

## 2026-11-29 — VPN/session regression: partial safety correction

- Separate required internet-protection failure and schedule restriction from parent-initiated pause; retain outstanding requests, remaining grants and rewards when required VPN protection is unavailable. Active sessions enter a separate protection-unavailable state. The shared backend rejects approval while an enabled web rule lacks confirmed protection, including for older clients.
- Root-cause evidence: managed mode applies `DISALLOW_CONFIG_VPN`; Android device-policy enforcement can revoke ordinary VPN authorization, while both AtlasKid VPN services explicitly opt out of always-on support. The old network controller called `SessionGate.pause` on permission failure, clearing pending requests. Device reported VPN available in maintenance and missing after managed entry. Android's AOSP device-policy implementation documents revocation behavior.
- Java 21 debug build and 30 Child JVM tests passed; 178 Python tests passed with the declared cryptography dependency provided in an isolated work directory. New APK has not been installed. The VPN authorization/policy conflict remains unresolved; physical UAT-09 through UAT-14 have not passed. No real-family approval was sent and 0.6.0-alpha remains unaccepted.

## 2026-11-29 — manual testing guide and current recovery

- Add a Turkish guide to the actual Windows, Child and Android Parent screens, parent-operated test procedures, settings, recovery, current limits and known verification gaps.
- On the physical Samsung installation from `99aaae6`, maintenance persisted across reboot and offline recovery was verified with the dedicated fixture: Lock Task exited and the fixture was unsuspended. The temporary fixture rule was disabled, existing family rules preserved, Wi-Fi restored, and Device Owner and ADB retained. The central approval check briefly reported no blockers after managed mode resumed. The tablet later entered parent maintenance again; no parent approval, rejection or session-time command was automated.
- The existing web rule reports VPN permission required. The family profile and parent settings were not changed. 0.6.0-alpha remains unaccepted.

## 2026-11-29 — consistent in-app and desktop branding

- The Child app's setup, waiting and active-session headers now use the same generated A-and-star icon as the launcher, instead of the earlier globe mark. The globe remains available as a decorative character elsewhere.
- Java 21 Child debug build and 29 JVM tests passed. The same-signature update was installed in place on the physical Samsung, and the new header was visually checked. Device Owner and ADB remain available; maintenance persisted after reboot. The new installation's offline fixture recovery remains unverified because the family has an active YouTube web rule; it was preserved and the shared approval guard was not bypassed.
- A Windows desktop shortcut to the current packaged parent application was created with the matching icon. It is separate from the existing project directory. No version number or release acceptance changed.

## 2026-11-29 — unified application icon

- Establish one owner-reference-based A-and-star vector as the canonical source for Android Child and Parent adaptive launchers, Windows executable, tray and frontend, and the iOS asset catalog. A documented generator produces the platform copies; icon artwork can be kept consistent without separate redesigns. Android Parent now declares its application icon explicitly.
- Java 21 Child and Parent debug builds passed; 29 Child JVM tests and 176 Python tests passed. The Windows frontend and packaged application built successfully, and the Windows executable contains the icon. iOS icon assets are prepared but cannot be compiled or verified without Xcode.
- Child and Parent debug APKs were installed in place with matching signing certificates on the Samsung and the existing Parent emulator. On the Child's new installation, maintenance persisted after reboot and an offline, fixture-only restriction was released successfully. The temporary fixture policy was disabled, Wi-Fi restored, Device Owner and ADB retained, and the shared approval check returned no blockers after managed mode was restored. No family approval or time command was sent.
- This is an icon milestone, not acceptance of 0.6.0-alpha.

## 2026-11-29 — opt-in quick maintenance

- Add an explicitly parent-enabled, disabled-by-default quick-maintenance switch in tablet parent settings. When enabled, the settings dialog offers a visible slider, 5/15/30-minute choices, and managed-mode entry without another password; a warning explains that anyone using the tablet can switch modes. Authentication remains required to change the setting.
- An isolated emulator verified that the switch persists and the unauthenticated control enters maintenance. On the physical tablet, parent-enabled quick mode entered managed mode and recovered offline through the slider; the isolated fixture was released, Device Owner and ADB were preserved, reboot evidence was recorded, and the temporary fixture rule was disabled. The shared approval guard reported no remaining blockers.

## 2026-11-29 — reconcile unknown daily usage

- Add a short-lived, signed parent-policy reconciliation for the unknown-history sentinel. It preserves recorded usage, remains bound to the Istanbul day, rejects active sessions, clock errors and replay, and does not change the central approval guard.
- The owner chose a 120-minute daily limit and requested that recorded sessions be counted. An isolated emulator verified reconciliation and replay prevention; physical installation and fresh installation-specific recovery verification are pending.

## 2026-11-29 — return from family call

- During an approved Android session, open the family call in a separate temporary task and close it on call completion, allowing Android to resume the previously visible app. If the session ended or Lock Task is active, return to the controlled Child screen. Call errors remain visible until dismissed.
- An isolated emulator opened Android Settings, entered and closed the call task, and resumed Settings. Child and Parent debug APKs were installed in place on their respective physical tablet and existing parent emulator; installation-specific recovery evidence and physical call behavior remain pending.

## 2026-11-29 — optional visible direct family call (development candidate)

- Add a family-controlled, disabled-by-default direct-call switch alongside the normal child-accepted call flow. When enabled, the authenticated tablet can automatically start a call only when the call screen is visible and the device is interactive and unlocked, the system media permissions already exist, and parent maintenance is inactive. The tablet shows a start notice before capture, media indicators and an end-call control; stopping or backgrounding ends capture. Android may block automatic activity launch; the visible notification remains the fallback.
- Disabling direct calling ends any active call. Explicitly requested capture never uses hidden camera or microphone activation. No camera or microphone system permission is auto-granted.
- Scoped signaling and an isolated browser test with simulated media verified visible automatic start and termination. Child and Windows builds passed; physical Android behavior, call audio/video and recovery after installing this candidate remain unverified.

## 2026-11-29 — daily total enforcement and Safety Center switches (candidate)

- Account for all approved recreational activity on the Child device against the parent profile's total daily limit, independent of the grant source and while offline. Use Europe/Istanbul day boundaries, persist accounting with the remaining grant, and fail closed for unknown migration history, suspicious clock drift and interrupted sessions on reboot. The shared parent approval guard requires the new tablet's reported budget. Existing balances are not deleted by migration, but first-day access is conservatively exhausted.
- Add parent-controlled audio, video and one-shot location switches to the modern Windows Safety Center and shared authorized parent API. Disabling a feature ends matching active requests; disabling location also removes its cached fix. Existing explicit child acceptance and OS permissions remain in effect.
- Correct the parent's automatic daily allowance reset to an Istanbul calendar day; retain existing families' current-day balance on migration. Daily reset and personal-device behavior need real installation validation.
- Java 21 Child build, isolated Android total-limit test, JVM tests, Windows frontend build and Python regression suite passed. The physical tablet has not received this candidate; its new installation-specific recovery evidence and real hardware call results are pending. 0.6.0-alpha remains unaccepted.

## 2026-11-29 — Safety Center audio routing correction

- Add Android's normal MODIFY_AUDIO_SETTINGS permission to Child and Android Parent so the system WebView can select a communication audio device. CAMERA and RECORD_AUDIO still require their usual runtime grants, and each call still requires the child's explicit acceptance.
- Both development APKs were rebuilt and installed in place; the permission was observed granted on the physical tablet. A real call after this correction remains unverified.
- The Child APK update invalidated installation-specific recovery evidence. The approval safety guard remains active pending new reboot and offline recovery verification. Daily recreational limits remain incomplete; 0.6.0-alpha is not accepted.

## 2026-11-29 — original bilingual vocabulary activities

- Add 35 original bilingual vocabulary items presented across three bands, with shuffled options, hints and explanations. Automatic evaluation remains server-authoritative; existing manual English tasks remain manual. Both parent applications can configure these activities.
- This is a vocabulary expansion, not the complete requested English curriculum; listening, pronunciation and picture matching remain open.

## 2026-11-29 — Android Parent learning and procedural mathematics milestone

- Android Parent adds device-scoped task editing, parent review, IANA reward time zone, recorded learning/usage reports and its app version. Parent endpoints require the existing authenticated credential; learning review is scoped to a paired device and duplicate reviews are rejected.
- Add original procedural addition, subtraction, multiplication, exact division, comparison and sequences at three difficulty bands. Answer keys remain on the server, with hints and post-submission explanations; the default for existing math tasks remains addition. Parent applications can select question types.
- This is a partial Academy expansion. Reading, English, logic and other required modules, robust daily total screen-time caps, fully verified physical lifecycle, location and consent-based calls remain incomplete. No live call, location or alpha acceptance is claimed.

## 2026-11-29 — unified parent management and launcher icon

- Moved tablet, policy, learning task and review, pairing, and parent-password recovery controls into the modern Windows Parent interface. Commands remain explicitly initiated by the parent and use the existing device and approval safety checks. The old separate window is no longer launched.
- Added an original A-and-star application mark based on the approved reference. Gave the Android launcher its own activity alias while keeping the existing home activity and device owner component. Isolated emulator installation and launcher resolution passed; actual Samsung icon visibility and installation-scoped recovery must be checked on the physical device after an update.
- Matching-signed Child APK installed over the Samsung app in active maintenance mode; ADB and Device Owner remain available and the launcher alias resolves. On the new installation, parent-authenticated maintenance survived reboot and offline recovery exited Lock Task and restored only the isolated fixture; its temporary rule was disabled and Wi-Fi restored. Physical launcher visibility is not yet visually confirmed.
- Parent re-enabled managed mode after recovery: Samsung reported LOCKED, both recovery flags true, no approval-readiness blockers and the isolated fixture unsuspended. Windows Parent and Android Parent remained open. No real-family approval, rejection, or timing command was automated.
- Component version numbers are unchanged; 0.6.0-alpha is not accepted.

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

# Changelog

## 2026-11-30 — per-session approval duration

- Windows and Android Parent now send a selected session duration with a signed approval; the shared bridge checks device capability, daily allowance, earned balance and duplicate requests. A stale Child cannot silently ignore a requested session limit.
- Child tracks the session cap separately from earned time and the Istanbul daily budget. Early termination charges actual use; offline session expiry retains unused balance. The timer service no longer zeros that balance when a shorter session ends. Automated Python, JVM and isolated emulator checks passed, including concurrent approvals, early termination and service expiry.
- The matching-signature Child APK was installed in place on the physical Samsung. Maintenance survived reboot, and offline Lock Task and fixture-only recovery succeeded on the new installation. Device Owner, ADB and the 120-minute daily budget remain. Parent apps were updated for the existing family. The family currently has mandatory web filtering enabled while VPN permission is unavailable, so central approval remains blocked until the authorized parent resolves that policy. Physical two-minute approval and expiry remain unverified; 0.6.0-alpha is not accepted.

## 2026-11-29 — physical recovery evidence

- On the existing installed Child build, verified maintenance across reboot and offline fixture-only recovery. The temporary fixture rule required a fresh expiry: the prior disabled fixture rules had already expired. Lock Task was LOCKED and the fixture was suspended before Wi-Fi was disabled; parent-enabled quick maintenance returned navigation and unsuspended the fixture while Device Owner and USB ADB remained. The original disabled fixture rule and Wi-Fi were restored. Both installation-scoped flags subsequently reported true, the shared approval guard returned ready, and a real-family request was created without approving it.
- The prior LOCKED-to-maintenance transition coincided with a recorded parent-recovery operation. Its precise initiating UI event was not recorded and is not established. Dismissing the settings dialog after managed entry left Lock Task active in this verification.
- Do not carry recovery evidence across APK updates based on a self-reported version or component list. A safely relaxed verifier would require independently verified build provenance and complete security dependency coverage, signing and device-integrity checks. No such mechanism is implemented; the existing guard remains in effect. Physical UAT-11–14 and 0.6.0-alpha acceptance remain open.

## 2026-11-29 — parent-controlled internet filtering

- Add a parent profile switch that keeps saved web rules while explicitly disabling their enforcement. Existing profiles default to enabled. The tablet reports whether protection is required; the shared approval guard requires the new setting and policy version to be acknowledged. Automatic reward resumption uses the same guard.
- Java 21 Child debug build and 31 JVM tests passed; Python regression and Windows frontend builds passed. The matching-signature Child update was installed in place on the Samsung; Device Owner and ADB survived and maintenance persisted across reboot. The family explicitly deferred filtering, so its web rules were kept and filtering was switched off.
- On this installation offline fixture recovery remains unverified: managed lock was observed briefly, but maintenance resumed before the fixture restriction could be verified. The fixture rule was restored to its prior disabled state. The central approval guard remains enabled; UAT-11 through UAT-14 have not been verified on this installation. 0.6.0-alpha remains unaccepted.

## Unreleased

### Parent pairing from the new Windows interface
- Generate a five-minute, single-use parent pairing QR and copyable payload only after local PC parent-password verification. Keep certificate pinning and existing parent token validation; rate-limit incorrect password attempts.
- Android Parent can scan or paste this payload and then explicitly connect; iOS source can paste it. The Android scanner depends on Google Play services and has not been camera-tested in this environment; iOS remains uncompiled.

### Kiosk confirmation and mobile parent integration
- Replace the immediate Lock Task confirmation check with a bounded asynchronous confirmation. Keep the durable interrupted-entry marker until Android confirms the lock; roll back on failure or timeout, and do not treat a pending lock as a successful approval condition. Repeated entry while already locked is idempotent.
- A physical Samsung reported a premature `NONE` confirmation followed by rollback during a real session transition. The proposed correction passed Android JVM tests and a targeted Device Owner emulator lock/cleanup test; physical recovery and lifecycle revalidation are required for the updated installation. A separate earlier `Can't lock due to auth` report remains unexplained.
- Android Parent sorts tablets by most recent report, preserves explicit selection, refreshes status, and disables decisions for stale or non-pending requests. The matching-signed APK was installed over the existing emulator app without clearing pairing data.
- iOS source renders recorded status with timestamps, refreshes periodically, and disables stale or non-pending requests; macOS/Xcode compilation and runtime remain unverified.

### Windows connected management preview
- Add dedicated screens for recorded usage charts, learning tasks, safety status, child profile and explicit application/site rules, with light and dark palettes. Missing measurements remain unavailable rather than being filled with demo values.
- Scope management changes and commands to the selected paired tablet, reject ambiguous identifiers, and only offer application rules for recorded non-system applications. Rules and profiles change only on explicit parent action. The device remains authoritative about whether a saved rule was applied.
- Pairing, account recovery and several advanced controls still require the existing legacy window; this is not a complete migration or visual acceptance of 0.6.0-alpha.

### Physical safety verification and approval rollback guard
- Prevent approvals when an enrolled Device Owner reports managed mode disabled, parent maintenance is active, or a failed kiosk entry left an error. This prevents a rolled-back managed-device failure from being treated as a healthy unmanaged session by the shared approval service.
- Installed the matching-signed a1bcec0 child debug APK in place on the SM-X230. Following parent-authorized maintenance, a real reboot preserved the maintenance deadline and recorded installation-scoped reboot evidence; Device Owner and ADB remained available. On the same installation, the parent entered Lock Task, the isolated fixture alone was targeted and observed suspended, and the parent initiated maintenance with no active network: Lock Task became NONE, the Samsung launcher appeared, and the fixture was restored. Installation-scoped offline and reboot evidence were both recorded. The temporary fixture policy was removed and Wi-Fi restored. The full parent-driven session lifecycle remains unaccepted.

### Managed approval readiness — implementation pending physical verification
- Replace the unconditional managed-mode rejection in source with one shared, fail-closed readiness evaluation. It requires current authenticated tablet state, Device Owner, managed lock task, no active maintenance/error, background timer and installation-bound recovery evidence; the Windows preview reports missing conditions.
- Apply the same readiness check to learning-reward session resumption and managed session termination; expose a parent-triggered end-session control in the Windows preview.
- Add child-side evidence for maintenance surviving an actual boot and for parent-authenticated offline Lock Task recovery with the tracked isolated test app restored and listed policies cleared. Evidence is invalidated by an APK update. This development flow requires the dedicated fixture and is not a production release design.
- Physical reboot reported maintenance still active and lock task inactive. USB ADB became unauthorized after reboot and did not recover following reconnect/server restart; the new build was not installed and physical isolated-app recovery has not been repeated. Existing production guard remains active. No parental approval or duration command was sent.

### Tablet-authorized PC password recovery
- Add a tablet parent-settings action that requests an eight-digit, three-minute, single-use PC password recovery code over the existing certificate-pinned connection using the paired tablet credential. PC recovery requires the code and a new password entered twice; existing family records and pairing credentials are preserved.
- Codes are held in server memory, limited to five guesses and one issuance per tablet per 30 seconds. The tablet app exposes the action after its parent password is verified; a compromised paired tablet credential remains a security boundary. Physical end-to-end recovery is not yet verified.

### Physical tablet update — 2026-11-29
- With parent-authorized five-minute maintenance, installed the matching-signature 26b80d2 debug APK in place on Samsung SM-X230. Pulled installed APK SHA-256 matches the built artifact; version remains 0.5.14-design.1 (20). Device Owner and ADB survived.
- The pre-existing dedicated suspension fixture changed from suspended to unsuspended during the old version's authenticated maintenance exit. On the updated build, the parent-verified settings showed 5, 15 and 30 minute choices; 15-minute maintenance was selected. A further parent-verified test entered LOCKED and returned to NONE and the Samsung launcher, while the fixture remained unsuspended and Device Owner and ADB survived. Relevant observed restrictions cleared.
- Updated-build recovery of a fixture newly suspended by AtlasKid, full offline isolation, physical reboot persistence and the complete parent-approved session lifecycle remain unverified.

### Maintenance across restart
- Persist the parent-authorized maintenance deadline and reconstruct the remaining time after reboot; a backwards wall clock restores at most the originally chosen duration, and expired or malformed deadlines do not restart maintenance. Explicit exit clears the deadline.
- Android JVM tests and debug build passed. Parent-authenticated maintenance allowed the in-place physical update; physical reboot validation remains pending.

### Kiosk safety correction in progress
- Centralize the fail-closed managed approval guard in the shared bridge, including direct open_device. Unknown, stale and managed state cannot approve; rejection remains available. Duplicate requests remain consumed once.
- Separate lock task navigation from explicit app policy; do not blanket suspend apps, avoid releasing untracked suspensions, exempt enabled accessibility services. Add selectable 5/15/30-minute parent maintenance and explicit re-entry.
- Isolated owner-enabled emulator: active Lock Task, suspension and restoration of the dedicated expiry fixture, listed restrictions clearing, maintenance and owner retention passed. Physical end-to-end lifecycle and comprehensive physical recovery remain unverified. Existing deployed packages require replacement before these fixes are active.

### Physical maintenance recovery observation
- On the Samsung SM-X230, after parent authentication and with Wi-Fi disabled, the maintenance action changed Android lock task from LOCKED to NONE and displayed the Samsung launcher while Device Owner remained active. Wi-Fi was restored and live synchronization resumed.
- This is not complete lifecycle acceptance: network isolation beyond Wi-Fi and every restored restriction were not independently verified. The current policy runtime can suspend all launchable user-installed apps while locked, conflicting with the instruction to leave personal apps untouched. Managed approval protection remains in place and no real-family approval, rejection or time command was sent.

### Windows Parent — recorded analytics and learning settings
- Render real recorded learning history and allow parents to edit existing task rewards and enabled status in the new frontend; changes occur only on explicit save.
- Managed kiosk approval remains guarded. Offline active-policy recovery, full lifecycle, and migration of other advanced controls remain open.

### Windows Parent visual integration in progress
- Connect the illustrated React/WebView dashboard to the existing local bridge for explicit approve/reject, time and 15-minute extension commands, with offline and pending-command checks.
- Protect approval while managed-mode recovery remains unverified; retain the existing advanced panel as a fallback after switching, rather than running two owners concurrently.
- Automated command tests use isolated family data. Physical approval and recovery remain unverified; the broader approved design and remaining pages are incomplete.

### Owner-approved design direction — first implementation, not accepted
- Preserve four owner-provided references and add original generated standalone Academy and rocket illustrations, with source notes and initial shared semantic tokens.
- Apply the new palette and illustrated Academy header to Android Child 0.5.14-design.1; install using an in-place update on the physical tablet. Apply the initial palette and illustrated dashboard header to Android Parent 0.1.1-design.1 on its emulator.
- Add a separate React/TypeScript/WebView2 desktop read-only preview; the existing parent service and family data remain authoritative. SwiftUI source gains an adaptive illustration asset but is unbuilt.
- This is not full visual fidelity or product completion. The new Windows frontend cannot send parent commands; Child emulator reported a startup ANR once; mobile parent remains unpaired with the real family. Kiosk and recovery were not tested.

### Atlas design work in progress
- Restructure Android Parent with family, screen time, Academy and settings navigation while retaining existing API operations. Add semantic light/dark palettes and Turkish/English UI labels.
- Redesign Child Academy and active-time compositions, improve dark text contrast, add a Windows navigation rail to existing actions, and update uncompiled SwiftUI layouts.
- This is a partial design preview, not 0.6.0-alpha acceptance. Windows dark mode, most requested screens, full localization and visual evidence remain incomplete.

### Product delivery preview — not 0.6.0 acceptance
- Install Android Child 0.5.13-alpha on the physical tablet without data removal; waiting screen and Academy theme updated. Existing server received its version.
- Add parent-specific HTTPS pairing and authenticated management API; build Android Parent 0.1.0-dev and test it with an isolated HTTPS family fixture.
- Add iOS SwiftUI parent API and Keychain integration as uncompiled source.
- Generate local TLS certificates without a Git-specific OpenSSL path and add a non-overwriting family data importer. Package and smoke-test an unsigned Windows preview.
- Full physical learning-to-kiosk lifecycle, safe managed recovery, full redesign, packaged physical pairing, iOS build and release acceptance remain open.

### Integrated preview development — not 0.6.0 acceptance
- Android Child 0.5.12-alpha adds Academy navigation while waiting for approval, hints and post-submission explanations, and offline addition practice that never grants rewards.
- Add minimal battery/charging/network telemetry, validated on the authenticated PC bridge; stale device status is not shown as live. No Wi-Fi identifiers, location, audio or video are collected.
- Add recorded category-level learning accuracy and clearly labeled estimated attempt elapsed time; old attempts remain untimed.
- Produce a reproducible, unsigned Windows Parent onedir preview with a stable per-user data directory; existing source-run pairing is not migrated automatically.
- The 0.6.0-alpha integrated release criteria remain unmet. Device Owner and kiosk behavior were not changed or physically validated in this milestone.

### Academy and local reward calendar
- Android Child 0.5.11-alpha adds a server-graded reading comprehension activity, accessible multiple-choice controls, per-question feedback, and recorded learning/reward totals in the Academy screen. The default reading activity needs parent approval; parents may configure automatic grading.
- Daily reward limits use a per-device parent-configurable IANA zone, defaulting to Europe/Istanbul. Backward clock jumps greater than five minutes block new rewards until corrected; legacy reward timestamps retain their historical fallback. Windows installations need the tzdata dependency.
- Add an initial, unbuilt SwiftUI Parent dashboard source prototype; it does not connect or pair. No Android Parent release is included in this milestone.

### Product milestone — Safety Center and learning rewards
- Add a read-only Windows Safety Center with Turkish/English labels, authenticated paired-device status and explicit stale/unavailable information. Location, calls, battery and charging are not fabricated or implemented.
- Expose a per-task daily reward cap in the Windows task editor. Enforce the cap again at reward issuance, including multiple pending attempts; record issue timestamps while migrating legacy reward databases without discarding data. The cap uses the UTC day.
- Android Parent, iOS Parent, consent-based calls, location sharing, dark mode, and store submission remain unimplemented or unverified in this milestone.

### Controlled physical-device tests — 2026-11-29
- On Samsung SM-X230 (Android 16), a dedicated non-system test package was suspended and recovered using AtlasKid's managed-mode recovery. Device Owner and ADB remained available; the test package was verified unsuspended afterward.
- After that recovery passed, a temporary debug build restricted package policy operations to the dedicated test package. Android managed lock task was entered and then recovered successfully on the physical tablet; Device Owner was retained. The original 0.5.10-alpha build was restored after testing.
- An approval-to-expiry cycle was attempted but its instrumentation timed out waiting for the activity to resume; the tablet placed the activity in a hidden freeform task. No approval, expiration, or relock was verified in that attempt. The simulated approval action was not reached, so the live parent approval and real-time expiry flow remain unverified in managed mode.
- A retry after closing the test-created hidden task reached kiosk entry but Android rejected startLockTask with a task authorization error. Automatic rollback succeeded; the stored remaining time was restored. This failure was separate from the earlier successful entry/recovery test and needs investigation before reliable managed-mode use.
- The production policy engine can suspend other user-installed apps while a managed session is inactive. Do not enable production managed mode for this test until the policy scope is reviewed against the parent's choices and personal-app protection is verified.
- Tablet left in normal mode, with lock task inactive and the dedicated test package unsuspended. The dedicated test package remains installed for follow-up testing.

### Fixed
- Preserve interrupted recovery operations for retry and prevent new kiosk entry while recovery remains pending.
- Persist an in-progress kiosk entry marker before applying policy and retry rollback after an interrupted entry; report rollback failures rather than hiding them.
- Continue a previously approved session's monotonic countdown when the parent PC is temporarily unavailable; starting a new session still requires parent connectivity.
- Allow normal Back navigation in standard mode, move the child app behind the system launcher after approval, and route Home presses to the launcher during approved standard-mode sessions.
- Generate approval timestamps and expiry from the same clock reading so a request cannot exceed the protocol's five-minute limit by a few milliseconds.
- Keep pending approval and offline notices visible in the parent panel when an older command result exists.
- Report rejected status bar restoration as a recovery failure and continue attempting the remaining recovery actions.
- Keep safe boot, factory reset, date/time and account configuration restrictions out of newly applied managed policies; an earlier safeguard was present only in a temporary copy. Recovery still clears these legacy restrictions.
- Use the same initial time allowance for approval decisions and display.
- Permit a fresh parent response when an unacknowledged response expires.
- Report device ownership separately from managed-mode activation.
- Add a parent-authorized managed-mode exit and attempt to undo every AtlasKid device restriction; preserve suspension recovery records before applying package changes. Physical recovery verification is pending.
- Exclude system apps from suspension and preserve access to platform recovery and account settings in managed mode.

### Added
- Add a guarded, isolated-emulator instrumentation fixture for screen-time expiry; it refuses the production Child package and any Device Owner target.
- Add a time-limited QR pairing flow, preserving TLS certificate pinning and manual pairing fallback.
- Mark debug builds test-only to preserve the development device-owner recovery path.

## 0.4.1-alpha

### Changed
- Use the Android system sans-serif font instead of bundled fonts with unverified redistribution rights.
- Exclude old IDE state and local security-sensitive files from version control.

### Security
- Document the recovery gate before restrictive managed-device tests.
## 2026-11-29 — Safety Center development candidate (not accepted)

- Add parent-initiated, tablet-accepted WebRTC call signaling scoped to paired devices and authenticated parents; the tablet and Android Parent call screens request operating-system media permission only after explicit tablet acceptance. Calls are foreground-only and are not recorded. Windows provides microphone and optional camera controls. The local network path has no TURN relay.
- Add one-shot, foreground-only child-consented location requests. Measurements include accuracy, timestamp, precision permission, and current/last-known source. Results stay in server memory and expire; deleting also cancels an in-flight request. Opening a map requires a separate disclosure because coordinates leave AtlasKid for the chosen external map provider.
- Isolated tests covered signaling authorization, explicit acceptance, per-device scope, deletion, expiration, and actual WebRTC audio/video transport between test browser instances with simulated media. An isolated Android emulator verified the Child WebView secure media APIs without activating sensors. These do not establish real hardware call or location success. Android debug builds and 171 Python tests plus five subtests passed.
- The Child development APK was installed in place on the physical SM-X230 during authorized maintenance; signing matched and Device Owner and ADB remained available. New installation recovery verification is pending. Android Parent 0.1.3-dev.1 was updated on the existing emulator without clearing data.
- On the latest Child installation, maintenance persisted over a physical reboot and the installation-specific reboot evidence was recorded. A real one-shot location request through the authenticated Android Parent account reached the Samsung; the owner accepted on the device and Android Parent received a current fix with accuracy, timestamp and permission metadata. No coordinates are recorded here. Offline isolated-fixture recovery remains pending.
- Total daily recreational limit enforcement across grants and offline sessions remains incomplete. Real-device video/audio calls, final product delivery, and acceptance of 0.6.0-alpha remain unverified.
## 2026-11-29 — visible incoming calls (development candidate)

- Show incoming family calls in front of other applications when the tablet is unlocked and the parent has enabled the feature and Android's overlay permission. Provide a parent-facing switch and links to Android's special-access settings; retain a high-priority call notification as a fallback. No camera or microphone is activated by the overlay itself.
- The call screen continues to use the existing acceptance or previously configured direct-call behavior and visible media indicators. Android may restrict display over protected screens; neither operating-system permissions nor the central recovery guard are bypassed.
- Java 21 build and 29 Android JVM tests passed. An isolated emulator brought the incoming call screen above Settings. The physical tablet update, installation-specific recovery checks and a real end-to-end call remain pending; the reported failure to start a call has not yet been diagnosed. 0.6.0-alpha remains unaccepted.

## 2026-11-29 — Windows call without an available microphone

- If Windows microphone access fails, keep the visible family call open with receive-only audio and tell the parent that the tablet cannot hear them. Video remains available when requested; terminating the call still closes the connection. A normal microphone grant still uses two-way audio.
- Frontend production build passed. A synthetic browser test verified microphone denial, a receive-only audio offer, a disabled microphone control and call termination; real hardware and the packaged panel remain to be verified.

## 2026-11-29 — incoming-call candidate installed on the physical tablet

- The owner authorized ending the active session. The first parent request timed out; after confirming the device remained active and no command was pending, a second request succeeded. The matching-signed Child APK from 642d1b0 was installed over the existing installation without clearing data. Device Owner and ADB were retained; Android overlay access was enabled by the owner.
- Maintenance persisted across a physical reboot and the current-installation reboot evidence was recorded. The controlled offline fixture recovery was not completed: managed-mode entry could not be observed, and the temporary fixture policy was disabled with the test application unsuspended. The tablet remained in maintenance with the central approval guard intact.
- The running Windows package was found to be an older 2bba66a build without the later direct-call setting. A new Windows package was built with the current backend and microphone fallback, and opened against the existing family. No real-family call result is claimed until a manual call is completed.

## 2026-11-29 — keep an accepted call visible when leaving its screen

- For an accepted call during an approved unlocked session or parent maintenance, enter Android picture-in-picture when the user leaves the call screen. If it cannot stay visible, the existing stop behavior ends capture. The camera/microphone indicator remains visible; closing the call still stops media.
- Show incoming calls above other apps during maintenance as well, but require a person at the tablet to accept before media starts, even if direct calling is enabled. Device lock, permissions and the managed approval guard remain intact.
- Java 21 build and 29 Android JVM tests passed. Isolated emulator checks verified visible PiP for an accepted call, rejection of PiP before acceptance, manual consent during maintenance, and the incoming call screen in front of Settings while in maintenance. These checks used no live camera or microphone; physical testing remains pending.

## 2026-11-29 — physical recovery for call-window update

- Installed the matching-signed 886a5c0 Child APK over the existing physical installation; Android overlay permission, Device Owner, ADB and family data were preserved. Maintenance persisted over reboot and recorded evidence for this installation.
- With the tablet offline and only the isolated test application targeted, confirmed Lock Task LOCKED and the fixture suspended; the quick parent maintenance control then returned Lock Task to NONE, restored the fixture and recorded current-installation offline recovery evidence. Wi-Fi was restored and the temporary fixture rule disabled.
- Managed mode was re-enabled with the fixture unsuspended and no active test policy; the shared approval guard reported no remaining blockers. Real audio/video, foreground presentation and picture-in-picture on the physical tablet remain to be verified by the owner.

## 2026-11-29 — owner-reported physical call

- Restarted the existing Windows panel and recovered the unresponsive Android Parent emulator without clearing its userdata; a copy of the emulator data was retained first. The same paired tablet was shown online in Android Parent, and the physical recovery evidence and Device Owner remained present.
- The owner reported that an incoming Windows Parent video call appeared in front on the physical tablet and connected. No independent audio/video quality or approved-session picture-in-picture result is claimed; that test is still awaiting the owner.

## 2026-11-29 — owner-reported picture-in-picture result

- The owner reported that the small call window and audio continued while using another application. The tablet reports picture-in-picture support and existing camera/microphone permission. No media was captured or inspected for this verification, and an active call was not present when device state was subsequently read.
