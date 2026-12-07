# Known Limitations (First Implementation)

- Only one host-owned native UI slot is active: `approved.plugin.detail`.
- Only four safe capabilities are enabled (`plugin.metadata`, `plugin.storage`, `plugin.themeTokens`, `plugin.localComputation`). All `host.*`, network, alarm, notification, and background capabilities are denied.
- Third-party package cryptographic signature verification is not yet enabled; packages carry explicit unsigned-dev warnings pending signing infrastructure.
