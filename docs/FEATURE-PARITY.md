# Feature parity restoration — floosy-compose vs floosy-app (Java)

Source of truth = `/home/administrator/.openclaw/workspace-guest/projects/floosy-app` (Java, v1.1.341).
Target = this repo (Kotlin/Compose migration, was only a CRUD skeleton).

## Foundation already added (parent)
- Entities/DAOs/repos: SmsRule, NearMiss, BalanceAlert, HomeTile, Opening, SmsIgnore
- `data/settings/AppPreferences` (DataStore): darkTheme, pageColors, onboarded
- DB version 2 + MIGRATION_1_2, DI bindings
- Do NOT edit: `data/local/FloosyDatabase.kt`, `di/*.kt`, `presentation/navigation/Navigation.kt`,
  `app/build.gradle.kts`, `AndroidManifest.xml`, `MainActivity.kt` (parent reserves these).

## Workstreams
1. SMS engine + rules + balance alerts (data/sms, data/notification, screens/sms)
2. Backup/restore + Settings
3. Installment engine + installments screens + salary table
4. Central monthly view + home grid + splash
5. Bank cards / visa / BankAhli + image crop

## Rules for children
- Kotlin only, match existing package layout `com.amr.floosy.*`.
- No gradle runs on this host (memory-starved); parent verifies on GitHub CI.
- Do not git commit/push.
