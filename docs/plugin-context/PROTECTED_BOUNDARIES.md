# Protected Host Boundaries

- AlarmManager and alarm scheduling (alarms/*)
- Direct Boot storage (DeviceProtectedAlarmStore, DirectBootAlarmCodec)
- Boot/time receivers (BootReceiver, AlarmReceiver)
- Ringing/full-screen alarm services (HardAlarmActivity, AlarmRingingService)
- Protected notification channels (AlarmChannelManager)
- Watchdogs and diagnostics (AlarmWatchdogWorker, DeviceSelfTestRunner)
- PIN/security & keystore cipher (PinSecurity, PinAttemptLimiter, AndroidKeystoreJournalCipher)
- Application ID (io.github.mobinis.cairn), namespace (com.selfcarehero.nativeapp), signing & AndroidManifest.xml
- Host Room AppDatabase v4 (data/*), DataStore & JSON Vault STORAGE_VERSION=25
- Host migrations (1->2->3->4) and host backup/import (BackupEngine, BackupSafManager)
