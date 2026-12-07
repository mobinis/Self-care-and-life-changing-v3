# Plugin Platform Changelog

## v1.0.0 (Host v3.5.0 / versionCode 36)
- Enforced strict 4-capability allowlist and deny-by-default `PluginCapabilityBroker`.
- Added ZIP central-directory & filesystem symlink rejection, JSON duplicate-key scanner, and DAG depth limit enforcement.
- Added structured plugin-owned `PluginRecordItem` storage with deterministic idempotency and confirmed isolated deletion.
- Consolidated native plugin rendering into single host-owned slot `approved.plugin.detail`.
