# Store policy notes — initial source check

Checked 2026-11-29. This is not a full compliance review or release approval. Recheck the current requirements at submission and map every actual data flow and permission.

- [Google Play Families policy](https://support.google.com/googleplay/android-developer/answer/9893335?hl=en): apps targeting children must satisfy the applicable Families requirements and accurately declare the target audience.
- [Google Play target API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-be): the official page currently identifies API 36 for standard new apps and updates, subject to device-category exceptions. Both Android apps currently target API 36; policy compliance is not established by this alone.
- [Apple App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/): privacy obligations apply to personal data from minors; if an app supports account creation, the guidelines require in-app account deletion. Confirm applicability to the final account model.
- [YouTube developer policies](https://developers.google.com/youtube/terms/developer-policies/): do not scrape applications or obtain scraped content. No channel-level tracking or unsupported blocking is claimed here.

Still to examine against the actual final product: monitoring-app declarations, Data Safety, disclosures, parental controls provisioning, foreground services, 16 KB release bundles, account deletion paths, iOS local network and media/location permission strings, retention, and all relevant jurisdiction-specific requirements. No store publication is authorized or performed.
