# AtlasKid development instructions

- Communicate with the project owner in Turkish. Use English for code, identifiers, comments and engineering documents.
- Inspect Git status, the active branch and the current source before edits. Preserve uncommitted work. Work on a feature branch and keep changes reviewable.
- Record the baseline and run existing tests before changing behavior. For the PC simulation run `python -m unittest discover -s tests -v` from the repository root. Record PASSED, FAILED, NOT RUN or BLOCKED for each relevant check.
- Preserve verified workflows and API behavior. Check source and test evidence before marking a capability verified. Update PROJECT_STATUS.md and DECISION_LOG.md when relevant.
- Use supported Android APIs and check device capabilities before applying policy. Get approval for sensitive provisioning, device wipes, account removal and destructive operations.
- Use explicit family and device authorization. Minimize child data, keep monitoring visible, redact logs and keep secrets and signing credentials outside Git. Use separate development, staging and production configurations.
- Review official Play and Android sources for policy decisions. Gate Play readiness on release artifacts, device tests and evidence for the actual shipped data flows and permissions.
- Get approval for major architectural changes, risky database migrations, paid services, public deployments and production publishing. Preserve application IDs unless the owner approves a change.
- Start visual work with Child Home, Waiting for Parent Approval and Parent Dashboard. Present rendered previews and obtain approval before expanding the redesign.
- Never force-push, merge, delete branches or rewrite history without explicit approval.
