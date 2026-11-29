# Version history

This file records observed development versions, not published releases.

- Android Child 0.5.10-alpha, versionCode 16: pending recovery blocks kiosk entry and is retained for retry; verified on the physical tablet without active policy. Active-policy recovery remains unverified.
- Android Child 0.5.9-alpha, versionCode 15: interrupted kiosk-entry recovery marker implemented and tested without active policy on the development tablet. Managed lock-task recovery remains unverified.
- Android Child 0.5.8-alpha, versionCode 14: an approved standard-mode session was tested for approximately 39 seconds without a network; the countdown continued and the tablet synchronized again after Wi-Fi restoration. Longer outages and expiry remain unverified.
- Android Child 0.5.7-alpha, versionCode 13: verified approved-session transition to the Samsung launcher, Home handling and background countdown in standard mode on 2026-11-29. Session expiry and managed-mode recovery remain open.
- Android Child 0.5.6-alpha, versionCode 12: installed on the development tablet on 2026-11-29; live rejection, approval and timer were verified with managed mode off. Request expiry clock consistency was fixed.
- Android Child 0.5.5-alpha, versionCode 11: installed on the development tablet on 2026-11-29. Recovery failure reporting and its unit coverage were improved; unrestricted recovery API and recent tablet synchronization passed. Active-policy recovery remains unverified.
- Android Child 0.5.4-alpha, versionCode 10: installed on the development tablet on 2026-11-29; recovery API and parent-authenticated offline UI smoke tests passed with managed mode off. Recovery from active policies remains unverified.
- Android Child 0.5.3-alpha, versionCode 9: present in source and on the development tablet on 2026-11-29. Recovery safeguards were introduced, but physical recovery acceptance remains open.
- Android Child 0.5.1-alpha, versionCode 7: earlier verified approval and timer observation. See project status for limits.
- Android Child 0.4.1-alpha: historical changes recorded in CHANGELOG.md.

Product, parent applications and protocol versions must be inventoried before producing a unified release manifest. No commercial release is asserted here.
