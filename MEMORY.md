# Floosy Compose — Project Memory

Distilled continuity for this repo. Raw logs live in the assistant workspace memory (2026-12-17).

## الحالة (2026-12-17)

- النسخة `2.0.0` (`versionCode 123`)، الحزمة `com.amr.floosy`.
- النسخة الجديدة من `floosy-app` (Java v1.1.341) — كل الشاشات والميزات اتنقلت (جولات 0→14، تفاصيل في `docs/FEATURE-COMPARISON.md`).
- **CI أخضر** (compile + 195 unit test) بعد 3 دفعات تصليح.
- **Release v2.0.0 منشور** على GitHub: `app-release.apk` (موقّع بمفتاح الإصدار الجديد) + `app-debug.apk`.

## القرارات التي لا تُنقض

| القرار | السبب |
|---|---|
| **المفتاح الجديد** `floosy-release.jks` (alias `floosy`) خارج الريبو في `../floosy-keystore/` | لا أسرار في الريبو. السرّ في GitHub Secrets |
| توقيع الإصدار env-gated في `app/build.gradle.kts` | لو مفيش أسرار (بناء محلي) لا يفشل البناء |
| `release.yml`: فك `KEYSTORE_BASE64` → build release + debug → gh release بملفّين | نشر نسختين زي طلب المستخدم |
| **Room v5** — أي جدول جديد: `version++` + `MIGRATION` + DI | تراكمي (4 migrations: 1→2→3→4→5) |
| **Shared file ownership للوكلاء** — الـ parent يكتب DB/DI/Navigation والـ components المشتركة بأسماء/توقيعات محددة | الطفلان المتوازيان ما يصطدموا |
| أسماء الأقسام القديمة (`fix_*`, `ahli`, `central`, `request`, `home`, `settings`) | متوافقة مع `PageColors` و`SharedPreferences("floosy_ui")` القديمة |
| `FoldViewModel` يكتب/يقرأ `floosy_ui` old pref | يفضل معمول زي القديم (`fold_<id>`) |
| `RefreshRow` يخزّن الوقت في `floosy_ui` بمفتاح `upd_<key>` | نظير `RefreshRowUi` القديم |

## تاريخ الجولات (مختصر)

- **0** — الترحيل الأولي: Compose/Hilt/Room(v1)/Migration.
- **1** — SMS reader/rules/receiver + backup + settings + InstallmentEngine + salary + home hero/grid.
- **2** — Central + cards/visa editors + photo/crop + fees + BankAhli + Splash + PageColors + Requests.
- **3** — home tile edit (delete/reorder/rename/icon) + IconPage + VisaMonths + SmsClassify + NearMiss/SmsIgnore + CardOpening.
- **4** — NearMiss engine + template engine + BankTemplate + PageSettings + Badges.
- **5** — OpMode (DB v3) + SchedWorker (WorkManager) + CardDeck + MonthCapsule + FoldViewModel.
- **6** — Backup images/SMS + CropStudio + OpMonth UI + fold wired + Pagination.
- **7** — SalaryNote (DB v4) + BankAhli SMS engine + BankAhliOpsSection.
- **8** — Bank clone + Backup scopes (10).
- **9** — VisaMonth store persisted (DB v5) + PageSettings deep + InstallmentPosted/CardText/DebtTemplate wiring + badge number.
- **10** — migrate legacy `visa_month_` prefs + auto-settle backfill posted rows.
- **11** — LauncherBadge + FloosyUiKit (FloosyFormat/PagerControls).
- **12** — NearMiss accept/ignore, BalanceAlerts pickers + signed threshold, LegacyCleanup (IslandsWipe) + invalidate.
- **13** — RefreshRow / OpsTable / BalanceBox + wiring in BankAhli & Central.
- **14** — PageColors applied to screens (PageTheme helpers).
- **Build/Release** — CI fixes (VisaMonthViewModel repo, 4 unit tests expectations, template trailing #), new signing key, workflow, tag v2.0.0.

## فخّات اتعلّمناها

- **الاختبارات المكتوبة بيد الأطفال** قد تحمل توقعات غلط (مثال: `opKey(null,…)` توقّع `"||0.00|"` والصحيح `"|0.00|"`؛ `salaryStamp` توقّع 0 لشهر فيه مرتب). راجع مقابل السلوك القديم قبل تعديل الكود.
- `tidy()` في القوالب يحوّل `ة → ه` (نفس قديم) — التوقعات لازم تستخدم `الساعه` مش `الساعة`.
- `RuleTemplateEngine.template` يحافظ على `#` الأخيرة لو الرسالة تنتهي برقم؛ ولو كله أرقام → `""`.
- 「VisaMonthViewModel」: مراقبة التخزين تستخدم `monthOpRepository.getByCard(...)` مش `repository`.
- `Currency`/connections: `android.provider.Telephony.Sms.Intents` (مش android.telephony).

## روابط وبيانات

- Repo: https://github.com/maegy2011/floosy-compose
- Release v2.0.0: https://github.com/maegy2011/floosy-compose/releases/tag/v2.0.0
  - `app-release.apk` 48,912,082 B — SHA-256 `288ab94e…a5f66` — شهادة `CN=Floosy` SHA-256 `D7:DA:2D:7D…40:95`
  - `app-debug.apk` 66,408,862 B — SHA-256 `56c7b10f…f96c0`
- Releases القديمة: v1.0.2 (unsigned debug فقط) — قبل الاستعادة الكاملة.
