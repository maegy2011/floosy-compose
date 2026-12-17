# Floosy — Before vs After Upgrade (screens, features, functions)

Date: 2026-12-17 · verified from source (no gradle run on host; CI is the compile gate)

## Sources
- **Before (legacy Java):** `/home/administrator/.openclaw/workspace-guest/projects/floosy-app` — v1.1.341 (`versionCode 341`), 136 `.java`, ~19,936 lines, 12 Activities + 1 BroadcastReceiver, SharedPreferences stores.
- **After (Kotlin/Compose):** `/home/administrator/.openclaw/workspace/projects/floosy-compose` — v2.0.0 (`versionCode 123`), ~125 `.kt`, 20 nav destinations, Room v4 (22 entities) + DataStore settings, Hilt DI.

Legend: ✅ restored · 🟡 partially restored · ❌ not restored.

## 1) Screens (before → after)

| # | Before (Activity) | After (Compose) | Status |
|---|---|---|---|
| 1 | `SplashActivity` | `screens/splash/SplashScreen.kt` (start destination, splash_full image, 1.2s) | ✅ |
| 2 | `MainActivity` (hero card deck, 3-col sections grid, add service, badges, signature) | `screens/home/HomeScreen.kt` + `HomeViewModel` — hero with `CardDeck` swipe + dots, 3-col tiles with PNG logos, edit mode (delete/reorder/rename/icon), `IconPicker`, badge on request tile, add service (new bank clone → `bank_template/{refId}`), signature | ✅ |
| 3 | `BankAhliActivity` (balances + ops + rules + fees + prepaid) | `screens/bankahli/BankAhliScreen.kt` + `BankAhliOpsSection` + `BankAhliEngine` (SMS ops, prepaid, debt, fees, installments) | ✅ |
| 4 | `CentralBankActivity` (monthly table, month nav, salary, rules, manual, opening) | `screens/central/CentralScreen.kt` + `CentralEngine` | ✅ |
| 5 | `CentralSettingsActivity` | settings card inside `CentralScreen` (opening balance + start date) | ✅ |
| 6 | `SettingsActivity` | `screens/settings/SettingsScreen.kt` + `BackupScreen` + `PageColorsScreen` + `SmsClassifyScreen` | ✅ |
| 7 | `PageSettingsActivity` (per-page settings) | `screens/pagesettings/PageSettingsScreen.kt` (hub: page color, cards, shortcuts) + per-feature editors | 🟡 hub-level |
| 8 | `CropStudioActivity` (rotate/crop/save) | `components/CropStudio.kt` + `CropBitmapOps.kt` + `CardPhoto.kt` (rotate, flip, zoom, tint, aspect) | ✅ |
| 9 | `IconPageActivity` | `screens/iconpage/IconPageScreen.kt` (route `icon_page/{iconKey}`) | ✅ |
| 10 | `RequestActivity` (threshold alerts) | `screens/requests/RequestsScreen.kt` | ✅ |
| 11 | `RequestSettingsActivity` (templates, threshold, schedules) | `screens/requests/RequestSettingsScreen.kt` | ✅ |
| 12 | `BankTemplateActivity` (clone of ahli per bank) | `screens/banktemplate/BankTemplateScreen.kt` (route `bank_template/{bankId}`) | ✅ |
| 13 | `SmsAlertReceiver` (BroadcastReceiver) | `data/sms/SmsReceiver.kt` (+ near-miss capture) | ✅ |

Compose-only destinations added for parity: `card_detail/{id}`, `card_editor/{id}`, `visa_card_editor/{id}`, `central_editor/{id}`, `sms_rules/{cardId}`, `balance_alerts`, `near_miss`, `sms_ignore`, `sms_classify`, `visa_months/{cardId}`, `backup`, `page_colors`, `page_settings/{pageKey}`, `icon_page/{iconKey}`, `bank_template/{bankId}`, `request_settings`.

## 2) Functional areas

| Area | Before (Java) | After (Kotlin) | Status |
|---|---|---|---|
| Home grid model | HomeGridStore/Render/Ui/Shapes, CircleTile, AddServiceSheet, TileDrag/Move/Lift/Delete/Purge | HomeTile entity+repo, `HomeViewModel` (defaultTiles/seed, add/delete/move/rename/setIcon), `TileIcons`, `HomeScreen` edit mode | ✅ |
| Hero gallery | BankCardGallery, CardDeckView/Cache/Motion, CardMonthCapsule, CardTextStore, VisaMonthStore, GalleryDots | `CardDeck.kt` (drag/parallax/fling/wrap) + `CardGallery.kt` + dots in HomeScreen | ✅ (no VisaMonth persisted store) |
| SMS reading | SmsReader, SmsCutoff, SmsPerm | `data/sms/SmsReader.kt`, `SmsCutoff.kt`, `SmsPerm.kt` | ✅ |
| SMS rules | RulesCardStore, RuleNear, RulePreview, RulesCardAdd/Edit/Ui, NearMissStore | `SmsRuleMatcher` (+ nearScore/isNearMiss/previewNearCount), `SmsRule` entity/repo, `SmsRulesScreen` with live preview + auto template, `RuleTemplateEngine`, `NearMissScreen` | ✅ |
| Balance alerts | BalanceAlertsStore/Form/Ui/View, BalanceAmountRow | `BalanceAlert` entity/repo, `BalanceAlertViewModel`, `BalanceAlertsScreen`, receiver check | ✅ |
| Notifications | RequestNotify, channels | `FloosyNotifications` (sms/balance/request/sched channels), `SchedWorker` (WorkManager 15m) + `SchedNotifyEngine`, `FloosyApp` enqueue | ✅ |
| Installments | InstallmentStore, InstallmentEngine, Installment*Ui | `InstallmentEngine` (30 tests), `InstallmentViewModel` (auto-settle), `InstallmentsScreen`, `InstallmentEditorScreen` | ✅ |
| Salary | SalaryStore, SalaryTableUi/Bar, SalaryCardUi, SalaryNotePop, CentralSalary | `SalaryViewModel`, `SalaryScreen` (month nav/totals/posts), `SalaryNoteDialog` + `SalaryNote` entity/repo (DB v4) | ✅ |
| Central bank | CentralStore, CentralSalary, CentralMatch, CentralMan*Ui, CentralSingleUi, CentralSettingsActivity, OpeningStore | `CentralEngine` (25 tests), `CentralViewModel`, `CentralScreen`, `CentralCardEditorScreen`, `Opening` entity/repo | ✅ |
| Backup / restore | BackupHelper, BackupScope*, BackupCardUi | `BackupManager` (19 tables + prefs + images base64 + optional SMS export + 10 scopes) + `BackupScreen` (scope chips) | ✅ |
| Settings / theme | SettingsActivity, PageColors, UiTheme | `SettingsScreen`, `AppPreferences` (DataStore: darkTheme/pageColors/onboarded), `PageColors.kt`, `PageColorsScreen`, `FloosyTheme` reads stored darkTheme | ✅ |
| Card photo / crop | CropStudioActivity/Bar, CropBitmaps, CropSaver, ColorWheelView, EditPhotoActivity | `CropStudio.kt` (rotate/flip/zoom/tint/aspect), `CropBitmapOps.kt`, `CardPhoto.kt`, `CardImageStore` | ✅ |
| Card fees | AdminFeeStore, TransferFeeStore, BankFeesUi, BankTransferFeeUi | `AdminFee`/`TransferFee` entities+repos, `FeeEditors.kt` (AdminFeeSection, TransferFeeSection) | ✅ |
| Bank cards / Visa | BankCardsStore, VisaCardsStore, BankTileStore, BankCloneStore, BankTilePrefs | `BankCard`/`VisaCard` entity+repo, screens + rich editors (photo, periodStart DatePicker, accountType dropdown), `CardOpeningSection`, `BankAhliEngine` (SMS ops), bank clone flow (r8) | ✅ |
| Visa monthly statements | VisaMonthStore, VisaMonth UI | `VisaMonthEngine` (~38 tests), `VisaMonthViewModel`, `VisaMonthsScreen` (+ OpMonth move/month override, MonthCapsule) | ✅ (live from SMS; no persisted month table) |
| Requests / min / schedules | RequestStore, RequestMinStore, RequestMatch, RequestLoader, RequestBadge, RequestCardView, SchedStore | `RequestEngine` (12 tests), `RequestViewModel` (alerts from SmsReader × templates, ignore), `SchedViewModel` (due items), `RequestSettingsScreen`, `RequestsScreen`, `SchedWorker` | ✅ |
| Op mode / month override | OpModeStore, OpMonthStore, OpTableUi, UiPager | `OpLineEngine` + `OpModeViewModel` + `OpLineMenu` + `OpMonthViewModel`; DB v3 (`op_modes`, `op_months`); pagination 20/page | ✅ |
| Fold state | FoldState | `FoldViewModel` (`floosy_ui` fold_<id> keys) + `rememberFoldState` wired in BankAhli/BankTemplate | ✅ |
| Badges | RequestBadge, RequestLoader counts | `BadgeEngine` + `BadgeViewModel` (home request tile badge) + `FloosyNotifications.notifyRequest` | ✅ (no launcher shortcut badge) |
| SMS classify table | SettingsActivity sender table | `SmsClassifyScreen` (via `VisaMonthEngine.senderCounts`) | ✅ |
| SMS ignore | RequestMatch ignore keys | `SmsIgnore` entity/repo + `SmsIgnoreScreen` | ✅ |
| Opening balances | OpeningStore (central + per-card) | `Opening` entity/repo; central card + `CardOpeningSection` per card | ✅ |
| Migration | (shared prefs → itself) | `MigrationManager` + `LegacyParsers` + `MigrationWorker` (reads old prefs into Room once) | ✅ (Compose-only) |
| Icons / IconKit | IconKit (getIdentifier fallback), 15 `ic_new_*` | copied `ic_new_*.xml` + `TileIcons` map + `IconPageScreen` | ✅ |
| Navigation helper | SmartBack | `navController.popBackStack()` | ✅ |

## 3) Data layer (SharedPreferences store → Room/DataStore)

| Legacy store | Kotlin |
|---|---|
| BankCardsStore (cards + movements + rules + fee links) | `BankCardEntity`, `BankMovementEntity`, `SmsRuleEntity`, `AdminFeeEntity`, `TransferFeeEntity` |
| VisaCardsStore | `VisaCardEntity` |
| InstallmentStore / InstallmentPosted | `InstallmentPlanEntity` |
| SalaryStore + CentralSalary notes | `SalaryPostEntity` + `SalaryNoteEntity` (r7) |
| SchedStore | `SchedItemEntity` |
| RequestStore / RequestMinStore | `RequestTemplateEntity` / `RequestMinEntity` |
| CentralStore (cards/rules/manuals) | `CentralCardEntity`, `CentralRuleEntity`, `CentralManualEntity` |
| RulesCardStore / NearMissStore | `SmsRuleEntity` / `NearMissEntity` |
| BalanceAlertsStore | `BalanceAlertEntity` |
| HomeGridStore | `HomeTileEntity` |
| OpeningStore | `OpeningEntity` |
| RequestMatch ignore keys | `SmsIgnoreEntity` |
| OpModeStore / OpMonthStore | `OpModeEntity` / `OpMonthEntity` (v3) |
| PageColors / theme flags | `AppPreferences` DataStore (`floosy_settings`) |
| FoldState | `FoldViewModel` → legacy `floosy_ui` SharedPreferences (same keys) |
| Images (`filesDir`) | unchanged (`BankCard.image` / `HomeTile.iconPath`); backup base64 (r6) |

DB version: **4** (migrations 1→2, 2→3, 3→4).

## 4) Numbers

| Metric | Before | After |
|---|---|---|
| Source files | 136 `.java` | ~125 `.kt` |
| Source lines | 19,936 | ~16,000 |
| Screens (Activities / nav routes) | 12 Activities | 20 routes |
| Entities / DAOs | — | 22 entities (Room v4) |
| Engines (pure, JVM-testable) | — | 9 (`InstallmentEngine`, `CentralEngine`, `VisaMonthEngine`, `RequestEngine`, `RuleTemplateEngine`, `BadgeEngine`, `OpLineEngine`, `SchedNotifyEngine`, `BankAhliEngine`) |
| Unit test files | Paparazzi snapshots (31) | 12+ JUnit4 files |
| DI | none | Hilt (modules + EntryPoints in receivers/worker) |

## 5) Still missing / differs

1. `CardTextStore` — legacy per-card text lines (bank name / last-4 / available balance) are computed in UI now, not a separate store.
2. Launcher app-icon badge (`RequestBadge` ShortcutBadger-style) — only notification badges.
3. Visa monthly statements computed live from SMS (no persisted months table like legacy VisaMonthStore).
4. `PageSettingsActivity` deep per-page editing is spread across screens (PageSettingsScreen is a hub).
5. Some legacy micro-helpers (`UiKit`, `UiPager`, `UiToast`, `Symbols`) are replaced by inline Compose equivalents.
6. Legacy `InstallmentPosted` store is synthesized from `plan.posted` (no separate posted table).
7. Debt template reads legacy `dbt_<cardId>` SharedPreferences (no Kotlin repository).
