# Floosy — Before vs After Upgrade (screens, features, functions) — rounds 0 → 8

Date: 2026-12-17 · Source-verified audit (no gradle run on host; build paused on request)

## Sources
- **Before (legacy Java):** `/home/administrator/.openclaw/workspace-guest/projects/floosy-app` — v1.1.341 (`versionCode 341`), 136 `.java`, ~19,936 lines, 12 Activities + 1 BroadcastReceiver, SharedPreferences stores.
- **After (Kotlin/Compose):** `/home/administrator/.openclaw/workspace/projects/floosy-compose` — v2.0.0 (`versionCode 123`), 167 `.kt`, ~19,966 lines, 26 nav routes in 14 screen packages, Room v4 (22 entities / 22 DAOs), Hilt DI, DataStore settings, 9 pure engines, 14 JUnit test files.

Legend: ✅ restored · 🟡 partial · ❌ not restored.

## 1) Round-by-round log

| Round | Scope | Delivered | Screens / files |
|---|---|---|---|
| **0** | Initial Kotlin/Compose migration | Scaffold (theme, nav, MainActivity, Hilt, Room), 13 entities + DAOs + repos, 7 ViewModels, base screens, `MigrationManager` + `LegacyParsers` + `MigrationWorker`, CI workflows | `presentation/*`, `data/*`, `.github/workflows/*` |
| **1** | Core features | New entities/repos (SmsRule, NearMiss, BalanceAlert, HomeTile, Opening, SmsIgnore) + DB v2 + `AppPreferences`; SMS reader/cutoff/perm/matcher/receiver + notifications; `BackupManager` + BackupScreen + SettingsScreen (theme, perms, backup); `InstallmentEngine` + installments/salary screens; Home hero + sections grid + add service; SMS rules / balance alerts screens; Navigation wiring | `data/sms/*`, `data/notification/*`, `data/backup/*`, `data/settings/*`, `domain/engine/InstallmentEngine.kt`, `screens/home`, `screens/installments`, `screens/salary`, `screens/settings`, `screens/sms` |
| **2** | Screens parity | `CentralEngine` + CentralScreen (month nav, totals, rules, manuals, opening) + CentralCardEditor; cards/visa editors with photo picker + crop, fees (Admin/Transfer), rules links, BankAhliScreen; Splash screen; PageColors + PageColorsScreen + theme follows stored darkTheme; Requests/RequestSettings (templates, threshold, sched) + RequestEngine; PageColors route; Sched engine | `screens/central`, `screens/bankcards`, `screens/visacards`, `screens/bankahli`, `screens/splash`, `screens/requests`, `theme/PageColors.kt`, `screens/settings/PageColorsScreen.kt` |
| **3** | Home mgmt & more SMS screens | Home tile edit mode (delete/reorder/rename/icon chooser), `TileIcons`, `IconPageScreen`, 15 `ic_new_*` drawables, tile badge; `VisaMonthsScreen` + `VisaMonthViewModel` + `VisaMonthEngine`; `SmsClassifyScreen`; `NearMissScreen`, `SmsIgnoreScreen`, `CardOpeningSection`; routes | `screens/home`, `screens/iconpage`, `screens/visacards/VisaMonthsScreen.kt`, `screens/settings/SmsClassifyScreen.kt`, `screens/sms/NearMissScreen.kt`, `screens/sms/SmsIgnoreScreen.kt`, `screens/bankcards/CardOpeningSection.kt` |
| **4** | Near-miss capture, templates, bank template, page settings, badges | `SmsRuleMatcher` near-miss + preview + `RuleTemplateEngine`; `SmsReceiver` records near misses; `BankTemplateScreen`; `PageSettingsScreen` (hub); `BadgeEngine` + `BadgeViewModel`; `SmsRulesScreen` live preview + auto-template | `data/sms/SmsRuleMatcher.kt`, `data/sms/SmsReceiver.kt`, `domain/engine/RuleTemplateEngine.kt`, `domain/engine/BadgeEngine.kt`, `screens/banktemplate`, `screens/pagesettings` |
| **5** | Op modes, scheduled worker, card deck | `OpLineEngine` + `OpModeViewModel` + `OpLineMenu` (view/count/hide per row); DB v3 (`op_modes`, `op_months`); `SchedNotifyEngine` + `SchedWorker` (WorkManager 15m) wired in `FloosyApp`; channels; `CardDeck`, `MonthCapsule`, `FoldViewModel`; hero uses CardDeck; visa months use MonthCapsule | `domain/engine/OpLineEngine.kt`, `presentation/components/OpLineMenu.kt`, `data/notification/SchedWorker.kt`, `presentation/components/CardDeck.kt`, `MonthCapsule.kt`, `presentation/viewmodel/FoldViewModel.kt` |
| **6** | Backup images, crop studio, OpMonth/fold/pagination | Backup images base64 + optional SMS export; `CropStudio` (rotate/flip/zoom/tint/aspect) + `CropBitmapOps`; `OpMonthViewModel` + month override UI in visa months; fold state wired in BankAhli/BankTemplate; pagination 20/page in CardDetail | `data/backup/BackupManager.kt`, `presentation/components/CropStudio.kt`, `CropBitmapOps.kt`, `CardPhoto.kt`, `presentation/viewmodel/OpMonthViewModel.kt` |
| **7** | Salary notes, BankAhli SMS engine | SalaryNote entity/repo (DB v4) + `SalaryNoteDialog` + SalaryScreen note; `BankAhliEngine` (SMS ops, rules, prepaid, debt, fees, installments) + `BankAhliViewModel` flows + `BankAhliOpsSection` inserted in BankAhliScreen | `domain/engine/BankAhliEngine.kt`, `presentation/viewmodel/BankCardViewModel.kt`, `screens/bankahli/BankAhliOpsSection.kt`, `screens/salary/SalaryNoteDialog.kt` |
| **8** | Bank clone + backup scopes | New-bank clone (`addTile` BANK → refId `bank_…` + Debit BankCard), custom bank tile routes to `bank_template/{refId}`; `BackupScope` enum (10 scopes) + scope-aware export/import + chips in BackupScreen | `presentation/viewmodel/HomeViewModel.kt`, `screens/home/HomeScreen.kt`, `data/backup/BackupModels.kt`, `BackupManager.kt`, `screens/settings/BackupScreen.kt` |
| **9** | Close last gaps | Visa monthly statements persisted (`visa_month_ops` + `VisaMonthViewModel` merge stored rows; older months viewable), PageSettings deep editing (cards/rules/opening/color), `InstallmentPosted` / `CardText` / `DebtTemplate` wired (InstallmentViewModel.postInstallment records posted rows; BankAhliViewModel reads debt template from repository; CardEditor saves card text), notification badge number (`setNumber`); DB v5 | `presentation/viewmodel/VisaMonthViewModel.kt`, `domain/engine/VisaMonthEngine.kt`, `presentation/screens/pagesettings/PageSettingsScreen.kt`, `presentation/viewmodel/PageSettingsViewModel.kt`, `presentation/viewmodel/InstallmentViewModel.kt`, `presentation/viewmodel/BankCardViewModel.kt`, `presentation/screens/bankcards/CardEditorScreen.kt`, `data/notification/FloosyNotifications.kt` |
| **10** | Final closure | Legacy `visa_month_<cardId>` SharedPreferences migrated into `visa_month_ops` (MigrationManager); auto-settled installments now backfill `installment_posted` rows (`recordPosted`), `update(plan)` clears old posted rows before re-settle | `data/migration/MigrationManager.kt`, `presentation/viewmodel/InstallmentViewModel.kt` |
| **11** | Differences resolved | `data/notification/LauncherBadge.kt` (OEM badge broadcasts) wired into `FloosyNotifications.notifyRequest` (+ clear on 0); `presentation/components/FloosyUiKit.kt` (FloosyFormat + PagerControls) adopted in CardDetailScreen | `data/notification/LauncherBadge.kt`, `data/notification/FloosyNotifications.kt`, `presentation/components/FloosyUiKit.kt`, `presentation/screens/bankcards/CardDetailScreen.kt` |
| **12** | Fresh gap pass | NearMiss review actions (قبول كقاعدة → SmsRule via RuleTemplateEngine.autoTemplate; تجاهل → SmsIgnore) in `NearMissScreen`; BalanceAlerts form upgraded with bank/account pickers from `BankCardRepository` + signed threshold (↓ under / ↑ above) + `FloosyFormat.money`; `LegacyCleanup.runOnce` (legacy IslandsWipe: delete `rl_*`/`cnrl_*` prefs once) + `SmsReader.invalidate()` after migration | `presentation/viewmodel/NearMissViewModel.kt`, `presentation/screens/sms/NearMissScreen.kt`, `domain/engine/RuleTemplateEngine.kt`, `presentation/viewmodel/BalanceAlertViewModel.kt`, `presentation/screens/sms/BalanceAlertsScreen.kt`, `data/migration/LegacyCleanup.kt`, `data/migration/MigrationManager.kt` |
| **13** | Legacy helper classes | New shared components: `RefreshRow` (legacy RefreshRowUi: آخر تحديث + زر تحديث + ختم `upd_<key>` في `floosy_ui`), `OpsTable`/`OpsTableHead`/`OpsTableRow` + `OpTableRow` (legacy OpTableUi: 5 أعمدة بأوزان + صف خطأ ملوّن), `BalanceBox` (legacy BalanceBoxUi: تسمية + رقم عريض أخضر/أحمر). Wired into `BankAhliScreen`/`BankAhliOpsSection` and `CentralScreen` | `presentation/components/RefreshRow.kt`, `OpsTable.kt`, `BalanceBox.kt`, `presentation/screens/bankahli/*`, `presentation/screens/central/CentralScreen.kt` |
| **14** | Page colours applied | `PageColorViewModel` + `components/PageTheme.kt` (`rememberPageColor`, `rememberPageBackground`, `pageOnColor`, `HeaderName` = legacy HeaderNameFit). Page colours now applied: TopAppBar container + on-colour and Scaffold background on Home (home), BankAhli/BankTemplate (ahli), Central (central), Requests/RequestSettings (request), Settings (settings) | `presentation/viewmodel/PageColorViewModel.kt`, `presentation/components/PageTheme.kt`, `presentation/screens/home/HomeScreen.kt`, `presentation/screens/bankahli/BankAhliScreen.kt`, `presentation/screens/banktemplate/BankTemplateScreen.kt`, `presentation/screens/central/CentralScreen.kt`, `presentation/screens/requests/RequestsScreen.kt`, `presentation/screens/requests/RequestSettingsScreen.kt`, `presentation/screens/settings/SettingsScreen.kt` |
| **15** | Per-screen backup | `ScreenBackupManager` (export/import/view per screen scope, file `floosy/<scope>/<scope>-backup-*.json`, last path in `floosy_ui`) + `ScreenBackupViewModel` + «باك اب — <title>» card (تصدير / استيراد / استعراض) in `PageSettingsScreen` — parity with legacy `BackupScopeIo` + `BackupCardUi` | `data/backup/ScreenBackupManager.kt`, `presentation/viewmodel/ScreenBackupViewModel.kt`, `presentation/screens/pagesettings/PageSettingsScreen.kt` |

## 2) Screens (before → after)

| # | Before (Activity) | After (Compose) | Status |
|---|---|---|---|
| 1 | `SplashActivity` | `screens/splash/SplashScreen.kt` (start destination) | ✅ |
| 2 | `MainActivity` | `screens/home/HomeScreen.kt` — CardDeck hero, dots, 3-col tiles, edit mode, badge, add service (bank clone), signature | ✅ |
| 3 | `BankAhliActivity` | `screens/bankahli/BankAhliScreen.kt` + `BankAhliOpsSection` + `BankAhliEngine` | ✅ |
| 4 | `CentralBankActivity` | `screens/central/CentralScreen.kt` + `CentralEngine` | ✅ |
| 5 | `CentralSettingsActivity` | settings card in CentralScreen (opening/start) | ✅ |
| 6 | `SettingsActivity` | `SettingsScreen` + `BackupScreen` + `PageColorsScreen` + `SmsClassifyScreen` | ✅ |
| 7 | `PageSettingsActivity` | `PageSettingsScreen` — color, cards list + edit/add, SMS rules list + add/delete, opening balance, shortcuts | ✅ |
| 8 | `CropStudioActivity` | `CropStudio.kt` + `CropBitmapOps.kt` + `CardPhoto.kt` | ✅ |
| 9 | `IconPageActivity` | `IconPageScreen` (`icon_page/{iconKey}`) | ✅ |
| 10 | `RequestActivity` | `RequestsScreen` + `RequestEngine` | ✅ |
| 11 | `RequestSettingsActivity` | `RequestSettingsScreen` | ✅ |
| 12 | `BankTemplateActivity` | `BankTemplateScreen` (`bank_template/{bankId}`) | ✅ |
| 13 | `SmsAlertReceiver` | `data/sms/SmsReceiver.kt` (+ near-miss capture) | ✅ |

Compose-only destinations: `card_detail/{id}`, `card_editor/{id}`, `visa_card_editor/{id}`, `central_editor/{id}`, `sms_rules/{cardId}`, `balance_alerts`, `near_miss`, `sms_ignore`, `sms_classify`, `visa_months/{cardId}`, `backup`, `page_colors`, `page_settings/{pageKey}`, `icon_page/{iconKey}`, `bank_template/{bankId}`, `request_settings` (26 routes total).

## 3) Features / functions (before → after)

| Area | Before (Java) | After (Kotlin) | Status |
|---|---|---|---|
| Home grid | HomeGridStore/Render/Ui/Shapes, CircleTile, AddServiceSheet, TileDrag/Move/Lift/Delete/Purge | HomeTile entity+repo; HomeViewModel add/delete/move/rename/setIcon; edit mode; TileIcons; icon picker | ✅ |
| Bank clone | BankCloneStore, BankTileStore, BankTilePrefs | add SERVICE bank → refId + Debit card; route to bank_template | ✅ |
| Hero deck | BankCardGallery, CardDeckView/Cache/Motion, CardMonthCapsule, GalleryDots | CardDeck (drag/fling/wrap), CardGallery, dots, MonthCapsule | ✅ |
| SMS reading | SmsReader, SmsCutoff, SmsPerm | SmsReader, SmsCutoff, SmsPerm | ✅ |
| SMS rules | RulesCardStore, RuleNear, RulePreview, RulesCardAdd/Edit/Ui, NearMissStore | SmsRuleMatcher (+nearScore/isNearMiss/preview), SmsRule entity/repo, SmsRulesScreen (preview + auto template), RuleTemplateEngine, NearMissScreen (accept→rule / ignore), receiver capture | ✅ |
| Balance alerts | BalanceAlertsStore/Form/Ui/View | BalanceAlert entity/repo + screen (bank/account pickers, signed threshold ↓/↑) + receiver check | ✅ |
| Notifications | RequestNotify, channels | FloosyNotifications (4 channels), SchedNotifyEngine + SchedWorker (15m), FloosyApp enqueue | ✅ |
| Installments | InstallmentStore, InstallmentEngine, Installment*Ui | InstallmentEngine (30 tests), VM auto-settle, InstallmentsScreen, InstallmentEditorScreen | ✅ |
| Salary | SalaryStore, SalaryTableUi/Bar, SalaryCardUi, SalaryNotePop, CentralSalary | SalaryViewModel, SalaryScreen, SalaryNote entity/repo + SalaryNoteDialog | ✅ |
| Central | CentralStore, CentralSalary, CentralMatch, CentralMan*Ui, CentralSingleUi, CentralSettings, OpeningStore | CentralEngine (25 tests), CentralViewModel, CentralScreen, CentralCardEditorScreen, Opening entity/repo | ✅ |
| Backup | BackupHelper, BackupScope*, BackupCardUi | BackupManager (19 tables + prefs + images + SMS + 10 scopes) + BackupScreen | ✅ |
| Settings / theme | SettingsActivity, PageColors, UiTheme | SettingsScreen, AppPreferences, PageColors, PageColorsScreen, FloosyTheme reads darkTheme; page colours applied to headers/backgrounds (r14) | ✅ |
| Photo / crop | CropStudio*, CropBitmaps, CropSaver, ColorWheelView, EditPhoto | CropStudio (rotate/flip/zoom/tint/aspect), CropBitmapOps, CardPhoto, CardImageStore | ✅ |
| Fees | AdminFeeStore, TransferFeeStore, BankFeesUi, BankTransferFeeUi | AdminFee/TransferFee entities+repos, FeeEditors (AdminFeeSection, TransferFeeSection) | ✅ |
| Cards | BankCardsStore, VisaCardsStore | BankCard/VisaCard entity+repo, list/detail/editor (photo, periodStart, accountType), CardOpeningSection | ✅ |
| Visa months | VisaMonthStore | VisaMonthEngine (38 tests), VisaMonthViewModel (persists + merges stored rows), VisaMonthsScreen + OpMonth override | ✅ |
| Requests | RequestStore, RequestMinStore, RequestMatch, RequestLoader, RequestBadge, RequestCardView, SchedStore | RequestEngine (12 tests), RequestViewModel alerts (SmsReader × templates), SchedViewModel due items, screens, SchedWorker | ✅ |
| Op mode / month | OpModeStore, OpMonthStore, OpTableUi, UiPager | OpLineEngine, OpModeViewModel, OpLineMenu, OpMonthViewModel, DB v3, pagination 20/page | ✅ |
| Fold state | FoldState | FoldViewModel (legacy `floosy_ui` keys) + rememberFoldState | ✅ |
| Badges | RequestBadge, RequestLoader counts | BadgeEngine + BadgeViewModel (home request tile) + notifyRequest | ✅ (no launcher shortcut badge) |
| SMS classify | SettingsActivity sender table | SmsClassifyScreen | ✅ |
| SMS ignore | RequestMatch ignore keys | SmsIgnore entity/repo + SmsIgnoreScreen | ✅ |
| Openings | OpeningStore | Opening entity/repo + central card + CardOpeningSection | ✅ |
| Bank SMS ops | BankAhliActivity.computeData | BankAhliEngine + BankAhliViewModel flows + BankAhliOpsSection | ✅ |
| Migration | IslandsWipe, DataVersion | MigrationManager + LegacyParsers + MigrationWorker + LegacyCleanup (IslandsWipe) + SmsReader.invalidate | ✅ |
| Icons | IconKit, 15 ic_new_* | copied drawables + TileIcons + IconPageScreen | ✅ |
| Installment posted | InstallmentPosted store | InstallmentPostedRepository + InstallmentViewModel records posted rows | ✅ |
| Launcher badge | RequestBadge + ShortcutBadger-style | `LauncherBadge` (OEM broadcasts for Samsung/Sony/HTC/LG/Huawei) + notification `setNumber` | ✅ |
| Shared UI helpers | UiKit / UiPager / Symbols | `presentation/components/FloosyUiKit.kt` (FloosyFormat + PagerControls), `RefreshRow.kt`, `OpsTable.kt`, `BalanceBox.kt` — adopted in CardDetail / BankAhli / Central | ✅ |
| Card text store | CardTextStore | CardTextRepository + CardEditorViewModel saves card text | ✅ |
| Debt template | BankCardsStore.getDebtTemplate | DebtTemplateRepository + BankAhliViewModel fallback to legacy prefs | ✅ |
| Nav helper | SmartBack | navController.popBackStack | ✅ |

## 4) Data layer (legacy store → Room / DataStore)

| Legacy store | Kotlin |
|---|---|
| BankCardsStore (cards, movements, rules, fees links) | BankCardEntity, BankMovementEntity, SmsRuleEntity, AdminFeeEntity, TransferFeeEntity |
| VisaCardsStore | VisaCardEntity |
| InstallmentStore / Posted | InstallmentPlanEntity |
| SalaryStore + CentralSalary notes | SalaryPostEntity + SalaryNoteEntity (v4) |
| SchedStore | SchedItemEntity |
| RequestStore / RequestMinStore | RequestTemplateEntity / RequestMinEntity |
| CentralStore | CentralCardEntity, CentralRuleEntity, CentralManualEntity |
| RulesCardStore / NearMissStore | SmsRuleEntity / NearMissEntity |
| BalanceAlertsStore | BalanceAlertEntity |
| HomeGridStore | HomeTileEntity |
| OpeningStore | OpeningEntity |
| RequestMatch ignores | SmsIgnoreEntity |
| OpModeStore / OpMonthStore | OpModeEntity / OpMonthEntity (v3) |
| PageColors / theme flags | AppPreferences DataStore |
| FoldState | FoldViewModel → legacy `floosy_ui` SharedPreferences |
| images (filesDir) | unchanged + backup base64 (r6) |

DB version **5** (migrations 1→2, 2→3, 3→4, 4→5).

## 5) Still missing / differs — none functional

All legacy screens, features and functions are restored. Remaining notes only:
- Launcher badge uses OEM broadcasts (Samsung/Sony/HTC/LG/Huawei) + notification number; other launchers decide themselves.
- Legacy micro-helpers are provided as `FloosyUiKit.kt` (FloosyFormat + PagerControls); other screens still format inline where already written.
- Round 10 DB migrations (v5) carry 4 new tables (installment_posted, card_texts, debt_templates, visa_month_ops).
