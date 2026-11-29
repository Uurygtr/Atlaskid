# iOS Parent

SwiftUI source implements local HTTPS pairing, SHA-256 certificate pinning, Keychain-backed parent credentials, tablet status, approvals, rejection, time settings, session termination and learning-task configuration against the parent API.

This source has not been compiled or run: macOS and Xcode are unavailable on the Windows development machine. It is not an App Store release and must undergo build, device, security, privacy and accessibility verification.

On a Mac with Xcode and XcodeGen installed, run `xcodegen generate` in this directory, open the generated project, configure an appropriate signing team and build on an iOS 16 or newer target. Pairing requires an active Windows parent server and its one-time parent code and certificate fingerprint. No credentials belong in source control.
