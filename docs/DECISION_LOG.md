# AtlasKid decision log

| Date | Decision | Rationale | Revisit when |
|---|---|---|---|
| 2026-11-29 | Pin Phase 0 to GitHub commit f75078d7098e459fc55510f172cf49ed11c646fe. | It is the reachable main baseline. The test evidence covers a Python simulator. | A newer canonical project checkout is supplied or identified. |
| 2026-11-29 | Use the existing Python tests as the simulation regression baseline. | They passed on Python 3.13.15 and cover timer and CLI behavior. Production integration needs separate evidence. | Production state and API contracts are approved. |
| 2026-11-29 | Propose Standard Mode as the public v1.0 path and assess Managed Mode separately in Phase 1. | Play installation cannot grant Device Owner; advanced policies depend on supported provisioning and recovery. | Permissions and device feasibility are validated and reviewed with the owner. |
| 2026-11-29 | Keep Play registration and rollout deferred while engineering preparation continues. | The owner postponed the fee. Console access affects declaration, track testing and submission. | The owner resumes registration. |
| 2026-11-29 | Retain the visual approval gate and defer implementation after Phase 0. | Device capabilities and state definitions determine how the three screens should behave. | Phase 1 is reviewed and visual work begins. |
