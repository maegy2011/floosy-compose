# Floosy — Before vs After Upgrade (Feature / Function / Screen comparison)

Date: 2026-12-17 · Author: parent session (verified against source, no compile)

Sources inspected
- **Before (legacy Java):** `/home/administrator/.openclaw/workspace-guest/projects/floosy-app` — version 1.1.341 (`versionCode 341`), 136 Java files, ~19,936 lines, 12 Activities + 1 BroadcastReceiver, SharedPreferences stores.
- **After (Kotlin/Compose):** `/home/administrator/.openclaw/workspace/projects/floosy-compose` — version 2.0.0 (`versionCode 123`), 117 Kotlin files (~11,000 lines) in the working tree, 16 nav destinations, Room v2 (19 entities) + DataStore settings.

Status legend: ✅ restored · 🟡 partial / in progress · ❌ not restored yet.

## 1) Screens

| # | Before (Activity / screen) | After (Compose destination) | Status |
|---|---|---|---|
| 1 | `SplashActivity` | `SplashScreen.kt` (splash_full image, auto finish) | 🟡 in progress (round 2) |
| 2 | `MainActivity` (hero card gallery + 3-col sections grid + add service + tile drag/delete + badges + view toggle + signature) | `HomeScreen.kt` + `HomeViewModel` — hero card with bank/visa preview + dots, 3-col tile grid with official logos (PNG `icon_bank_alahli`, `icon_central_bank`, `icon_we`, `icon_etisalat`, `icon_vodafone`, `icon_request`), "إضافة خدمة" dialog (بنك/ريكوست/اتصالات), "الأقسام" + "تقرير الشهر", signature footer | 🟡 mostly restored — missing: tile drag/reorder, delete UI (ViewModel has deleteTile), badge counters, grid/list toggle |
| 3 | `BankAhliActivity` (بنك الأهلي: balances, ops, rules, fees, prepaid) | `BankAhliScreen` (new package `presentation/screens/bankahli`) | 🟡 in progress (round 2) |
| 4 | `CentralBankActivity` (monthly table, month swipe, salary, rules, manual rows, opening) | `CentralScreen.kt` + `CentralEngine` + `CentralViewModel` — month nav (السابق/التالي), month card (الرصيد الحالي/السابق + حالة الراتب), ops table, manual add/delete, rules add/delete, opening balance + start date | ✅ restored |
| 5 | `CentralSettingsActivity` | embedded "settings card" inside `CentralScreen` (opening balance/start) | ✅ restored |
| 6 | `SettingsActivity` (general, backup export/import/preview, SMS sender classification, colors, theme) | `SettingsScreen.kt` (theme toggle via AppPreferences, backup link, page colors link, SMS permission, about) + `BackupScreen.kt` (SAF export/import of all 19 tables JSON) | ✅ restored (SMS sender classification table ❌ not restored) |
| 7 | `PageSettingsActivity` (per-page settings: cards/rules/manual/fees/period editors) | — no direct screen yet; parts are in card detail/editor + `SmsRulesScreen` + `CentralScreen` | ❌ not restored as a page |
| 8 | `CropStudioActivity` (crop/rotate/save photo) | `presentation/components/CardPhoto.kt` (photo picker + basic handling) | 🟡 in progress (round 2) |
| 9 | `IconPageActivity` (custom tile icon) | — | ❌ not restored |
| 10 | `RequestActivity` (threshold alerts list) | `RequestsScreen.kt` | 🟡 in progress (round 2) |
| 11 | `RequestSettingsActivity` (templates, min threshold, schedule notify, repeat) | `RequestSettingsScreen.kt` | 🟡 in progress (round 2) |
| 12 | `BankTemplateActivity` | — | ❌ not restored |
| 13 | `SmsAlertReceiver` (BroadcastReceiver) | `data/sms/SmsReceiver.kt` (`com.amr.floosy.data.sms.SmsReceiver`) | ✅ restored |

Additional Compose-only screens added during restoration:
- `CardDetailScreen` + `CardEditorScreen` (bank card) — enriched (photo, movement, fees) 🟡 in progress
- `VisaCardsScreen` + `VisaCardEditorScreen` — same family 🟡 in progress
- `InstallmentsScreen` + `InstallmentEditorScreen` — ✅ restored
- `SalaryScreen` — ✅ restored
- `SmsRulesScreen` (`sms_rules/{cardId}`) — ✅ new
- `BalanceAlertsScreen` (`balance_alerts`) — ✅ new
- `CentralCardEditorScreen` (`central_editor/{cardId}`) — ✅ wired
- `BackupScreen` (`backup`) — ✅ new

## 2) Functions / feature matrix

| Area | Before (Java) | After (Kotlin) | Status |
|---|---|---|---|
| **Home grid model** | `HomeGridStore` (6 fixed + custom, `fix_*` ids, TYPE_BANK/REQUEST/PHONE, locked), `HomeGridRender/Ui/Shapes`, `CircleTile`, `AddServiceSheet`, `TileDrag/Move/Lift/Delete/Purge` | `HomeTile` entity + `HomeTileRepository` + `HomeTileDao`, seed of the 6 fixed tiles (`HomeViewModel.defaultTiles`), tile visuals in `HomeScreen` | ✅ data + display, ❌ drag/reorder |
| **Hero card gallery** | `BankCardGallery`, `CardDeckView/Cache/Motion`, `CardMonthCapsule`, `CardKit`, `CardTextStore`, `GalleryDots`, `VisaMonthStore` | hero card in `HomeScreen` (single card + dots from BankCard+VisaCard lists), `presentation/components/CardGallery.kt` | 🟡 simple gallery (no deck animation, no VisaMonthStore) |
| **SMS reading** | `SmsReader` (content://sms, cache), `SmsCutoff`, `SmsPerm` | `data/sms/SmsReader.kt`, `SmsCutoff.kt`, `SmsPerm.kt` | ✅ restored |
| **SMS rules matching** | `RulesCardStore`, `RuleNear`, `RulePreview`, `RulePreviewUi`, `RulesCardAdd/Edit/Ui`, `NearMissStore` | `data/sms/SmsRuleMatcher.kt` (normalizeArabicDigits, ruleKeys, matches, previewCount, nearScore), `SmsRule` entity/repo, `SmsRulesScreen`, `NearMissRepository` (no UI) | ✅ core, 🟡 preview/near-miss review UI missing |
| **Balance alerts** | `BalanceAlertsStore/Form/Ui/View`, `BalanceAmountRow` | `BalanceAlert` entity/repo, `BalanceAlertViewModel`, `BalanceAlertsScreen`, receiver check | ✅ restored (threshold check from incoming SMS) |
| **Notifications** | `RequestNotify`, notification channels in receivers | `data/notification/FloosyNotifications.kt` (channels `floosy_sms`, `floosy_balance`) | ✅ restored |
| **Installments** | `InstallmentStore`, `InstallmentEngine` (amountAt, settle, salaryGaps), `InstallmentCardUi/FormUi/FormKit/PopUi/Posted` | `domain/engine/InstallmentEngine.kt` (same math + settle + salaryGaps, 30 tests), `InstallmentViewModel` (auto-settle), `InstallmentsScreen` (summary/progress/next due), `InstallmentEditorScreen` (validation, date picker, due modes ثابت/مرتب) | ✅ restored |
| **Salary** | `SalaryStore`, `SalaryTableUi`, `SalaryTableBar`, `SalaryCardUi`, `SalaryNotePop`, `CentralSalary` | `SalaryViewModel` (months, totals), `SalaryScreen` (month nav, month total, posts CRUD, delete-month) | ✅ restored (salary note popup ❌) |
| **Central bank** | `CentralStore`, `CentralSalary`, `CentralMatch`, `CentralMan*Ui`, `CentralSingleUi`, `CentralSettingsActivity`, `OpeningStore` | `domain/engine/CentralEngine.kt` (month math, sums, previous balance, salary stamps, 25 tests), `CentralViewModel`, `CentralScreen`, `CentralCardEditorScreen`, `Opening` entity/repo | ✅ restored |
| **Backup / restore** | `BackupHelper` (prefs + files + SMS text), `BackupScope*`, `BackupCardUi` | `BackupManager` + `BackupSummary`, `BackupViewModel`, `BackupScreen` (SAF JSON export/import, 19 tables + preferences) | ✅ restored (image files/SMS text snapshot ❌ out of scope) |
| **Settings / theme** | `SettingsActivity`, `PageColors`, `UiTheme` (tokens), `values-night` | `SettingsScreen`, `AppPreferences` (DataStore: darkTheme, pageColors, onboarded), `PageColorsScreen` in progress; theme tokens in `presentation/theme` | 🟡 mostly (page colors in progress) |
| **Card photo / crop** | `CropStudioActivity`, `CropStudioBar`, `CropBitmaps`, `CropSaver`, `CropFrameView`, `ColorWheelView`, `EditPhotoActivity`, `TouchImageView` | `presentation/components/CardPhoto.kt` (picker) 🟡 in progress | 🟡 in progress |
| **Card fees** | `AdminFeeStore`, `TransferFeeStore`, `BankFeesUi`, `BankTransferFeeUi` | `AdminFee` / `TransferFee` entities/repos, `presentation/components/FeeEditors.kt` 🟡 | 🟡 in progress |
| **Bank cards / Visa cards** | `BankCardsStore`, `VisaCardsStore`, `BankTileStore`, `BankTilePrefs`, `BankCloneStore` | `BankCard`/`VisaCard` entity+repo, screens + editors, `BankCardsScreen` | 🟡 in progress (photo/fees) |
| **Requests / min threshold / schedules** | `RequestStore`, `RequestMinStore`, `RequestMatch`, `RequestLoader`, `RequestBadge`, `RequestCardView`, `SchedStore` | `RequestTemplate`/`RequestMin`/`SchedItem` entities+repos, `RequestViewModel`, `SchedViewModel`, `RequestsScreen`, `RequestSettingsScreen`, `RequestEngine` (in progress) | 🟡 in progress |
| **Op line mode/month override** | `OpModeStore`, `OpMonthStore`, `OpTableUi`, `FoldState`, `RefreshRowUi`, `ReviewUi` | — | ❌ not restored |
| **Opening balances (cards)** | `OpeningStore` per scope | `Opening` entity/repo exists, only central scope UI | 🟡 central only |
| **SMS ignore (request ignore keys)** | `RequestMatch` ignore via prefs | `SmsIgnore` entity/repo exists, no UI | ❌ no UI |
| **Icons / IconKit** | `IconKit` (getIdentifier fallback), `IconPageActivity`, 15 `ic_new_*` vectors | Compose Material icons + copied logos; no IconPage | ❌ not restored |
| **Navigation helper** | `SmartBack` | `navController.popBackStack()` | ✅ equivalent |
| **Utilities** | `DateTimeUi`, `Symbols`, `UiPager`, `UiToast`, `UiState`, `UiKit` helpers | inline Compose helpers in each screen | ✅ equivalent |

## 3) Data layer

| Before (SharedPreferences store) | After (Room v2 entity) |
|---|---|
| `bank_cards` (BankCardsStore, 354 lines) | `BankCardEntity` (`bank_cards`) |
| movements (in BankCardsStore) | `BankMovementEntity` (`bank_movements`) |
| `visa_cards` (VisaCardsStore) | `VisaCardEntity` (`visa_cards`) |
| `InstallmentStore` | `InstallmentPlanEntity` (`installment_plans`) |
| `SalaryStore` | `SalaryPostEntity` (`salary_posts`) |
| `SchedStore` | `SchedItemEntity` (`sched_items`) |
| `RequestStore` (templates) | `RequestTemplateEntity` (`request_templates`) |
| `RequestMinStore` | `RequestMinEntity` (`request_min`) |
| `TransferFeeStore` | `TransferFeeEntity` (`transfer_fees`) |
| `AdminFeeStore` | `AdminFeeEntity` (`admin_fees`) |
| `CentralStore` cards | `CentralCardEntity` (`central_cards`) |
| `CentralStore` rules | `CentralRuleEntity` (`central_rules`) |
| `CentralStore` manual | `CentralManualEntity` (`central_manuals`) |
| `RulesCardStore` (per-card rules) | `SmsRuleEntity` (`sms_rules`) — new |
| `NearMissStore` | `NearMissEntity` (`near_miss`) — new |
| `BalanceAlertsStore` | `BalanceAlertEntity` (`balance_alerts`) — new |
| `HomeGridStore` | `HomeTileEntity` (`home_tiles`) — new |
| `OpeningStore` | `OpeningEntity` (`openings`) — new |
| `RequestMatch` ignores | `SmsIgnoreEntity` (`sms_ignores`) — new |
| UI prefs (`floosy_ui`, theme) | `AppPreferences` DataStore (`floosy_settings`: darkTheme, pageColors, onboarded) |
| images in `filesDir` | still `filesDir` (image field stores path/name) |
| `VisaMonthStore`, `CardTextStore`, `OpModeStore`, `OpMonthStore`, `BankTileStore`, `BankCloneStore`, `BankTilePrefs`, `PageColors` legacy keys | ❌ no Room entity/DataStore mapping yet |

A one-time `MigrationManager` + `LegacyParsers` + `MigrationWorker` reads legacy SharedPreferences keys and populates Room (from migration round 0).

## 4) Numbers

| Metric | Before | After (working tree) |
|---|---|---|
| Source files | 136 `.java` | 117 `.kt` |
| Source lines | 19,936 | ~11,000 |
| Activities / destinations | 12 Activities | 16 nav routes |
| Unit test files | Paparazzi snapshots (31) | 7 JUnit4 files (SmsRuleMatcher, InstallmentEngine, CentralEngine, SmsParser, BankCardViewModel, SalaryViewModel, LegacyParsers) |
| DI | none (manual singletons/stores) | Hilt (22 modules/bindings) |
| Database | SharedPreferences (~20 stores) | Room 19 entities + DataStore |

## 5) Still missing (after current round)

1. `PageSettingsActivity` equivalent page (per-page editing bundled into screens).
2. `IconPageActivity` + `IconKit` (custom tile/selector icons).
3. `BankTemplateActivity`.
4. Tile drag/move/lift/delete, badge counters, grid/list toggle on Home.
5. `NearMiss` review UI, SMS-ignore UI.
6. `VisaMonthStore` monthly visa statements + `CardTextStore`, `OpModeStore`, `OpMonthStore`.
7. `SettingsActivity` SMS-sender classification table.
8. Crop studio advanced controls (rotate/color-wheel).
9. Card deck animation (`CardDeckView`).
10. Backup image files + SMS text snapshot (legacy full backup included them).

---

## Update — rounds 2 to 6 (after restoration)

| Item | Status after rounds 2-6 |
|---|---|
| Splash | ✅ `presentation/screens/splash/SplashScreen.kt` (start destination) |
| BankAhli / BankTemplate | ✅ `bankahli/BankAhliScreen.kt`, `banktemplate/BankTemplateScreen.kt` + fees + rules links |
| Card photo + crop | ✅ `components/CardPhoto.kt` (picker + crop) → round 6 CropStudio (rotate/flip/zoom/aspect) |
| Card fees | ✅ `components/FeeEditors.kt` (admin + transfer) |
| Visa monthly statements | ✅ `visacards/VisaMonthsScreen.kt` + `VisaMonthEngine` + `VisaMonthViewModel` |
| Central settings/opening | ✅ in `CentralScreen` + `CentralEngine` |
| Page colors | ✅ `theme/PageColors.kt` + `settings/PageColorsScreen.kt` |
| Requests / threshold / templates / schedules | ✅ `RequestEngine`, `RequestsScreen`, `RequestSettingsScreen`, `RequestViewModel` |
| Sched notifications | ✅ `data/notification/SchedWorker.kt` + `SchedNotifyEngine` (WorkManager, wired in `FloosyApp`) |
| Home tile mgmt | ✅ edit mode (delete/reorder/rename/icon), `TileIcons`, `IconPageScreen` |
| Badges | ✅ `BadgeEngine` + `BadgeViewModel` (home request tile badge) |
| SMS classify | ✅ `settings/SmsClassifyScreen.kt` |
| NearMiss + SMS ignore | ✅ `sms/NearMissScreen.kt`, `sms/SmsIgnoreScreen.kt` + capture in `SmsReceiver` |
| Rule preview / auto template | ✅ `RuleTemplateEngine` + preview in `SmsRulesScreen` |
| OpMode (show/hide rows) | ✅ `OpLineEngine` + `OpModeViewModel` + `OpLineMenu` (+ DB v3 `op_modes`) |
| OpMonth (move row to month) | ✅ round 6 (`OpMonthViewModel` + `op_months` + VisaMonthsScreen override) |
| Fold state | ✅ `FoldViewModel` (legacy `floosy_ui` fold_<id> keys) + wired |
| Card deck animation | ✅ `components/CardDeck.kt` + `MonthCapsule.kt` |
| Pagination (UiPager) | ✅ round 6 (CardDetail movements 20/page) |
| Backup extras | ✅ round 6 (images base64 + optional SMS export, include flags) |

### Still not restored after round 6
1. `SalaryNotePop` (per-month salary note text) — needs a note field/table.
2. `CardTextStore`, `BankTilePrefs`, `BankCloneStore` (legacy bank-tile store variants).
3. Legacy dynamic SMS balance computation inside BankAhli (`computeData`: ops from SMS + prepaid rules).
4. Launcher app badge (`RequestNotify`/`ShortcutBadger`-like) — only notification-based badge is done.
5. Backup scopes (per-scope restore picker) — only include flags.
