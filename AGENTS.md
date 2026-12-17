# AGENTS.md — Floosy Compose (قاعدة معرفة المشروع)

**آخر تحديث:** 2026-12-17 · **الإصدار:** `2.0.0` (`versionCode 123`) · **الحزمة:** `com.amr.floosy`

تطبيق أندرويد عربي RTL (Kotlin + Jetpack Compose + Material 3) — النسخة الجديدة من `floosy-app` (Java، v1.1.341).
كل الشاشات والميزات القديمة اتنقلت/استُعيدت (انظر `docs/FEATURE-COMPARISON.md`).

## الأوامر

```bash
# GitHub CI هو بوابة التحقق (الهوست ضعيف الذاكرة — متشغّلش gradle محليًا إلا لو مضطر)
gh run list --repo maegy2011/floosy-compose --limit 3
gh run view <id> --repo maegy2011/floosy-compose --log-failed | grep -E "e: |FAILED"

# الإصدار
git tag vX.Y.Z && git push origin vX.Y.Z     # يشغّل release.yml (توقيع + نشر)

# محليًا
./gradlew assembleDebug    # debug
./gradlew test             # 195 unit tests
```

## المعمارية

- **الحزمة:** `com.amr.floosy` — `data/` (Room + repos + sms + backup + settings + notification + migration) · `domain/` (models · repo interfaces · engine) · `presentation/` (navigation · theme · components · screens · viewmodel).
- **DI:** Hilt — `di/DatabaseModule.kt` (DB + DAOs)، `di/RepositoryModule.kt` (bindings). أي DAO/Repo جديد لازم يُسجّل في الاتنين.
- **DB:** Room **v5** — `data/local/FloosyDatabase.kt` (`@Database` entity list + `entity → dao`). أي إضافة: زوّد `version` + `MIGRATION_n_n+1` في نفس الملف + سجّل في `DatabaseModule`.
- **Migration:** `data/migration/MigrationManager.kt` (يقرأ SharedPreferences القديمة ويحوّلها لـ Room) + `LegacyCleanup` (IslandsWipe) + `MigrationWorker`.
- **المحركات النقية (JVM-testable):** `domain/engine/*.kt` — `InstallmentEngine`, `CentralEngine`, `VisaMonthEngine`, `RequestEngine`, `RuleTemplateEngine`, `BadgeEngine`, `OpLineEngine`, `SchedNotifyEngine`, `BankAhliEngine`.
- **الحالة:** ViewModels بـ StateFlow (`SharingStarted.WhileSubscribed(5000)`)، `UiState<T>` sealed.
- **Navigation:** `presentation/navigation/Navigation.kt` — 26 route (startDestination = `splash`).

## قواعد ثابتة

1. **الميزانية على الهوست:** لا تشغّل `./gradlew` محليًا (OOM) — ادفع وشوف CI.
2. **قبل أي دفع:** شغّل/تأكد من `git status` — لا تدفع أسرارًا. الـ keystore خارج الريبو في `../floosy-keystore/` (GitHub Secrets).
3. **التوقيع:** `app/build.gradle.kts` فيه `signingConfigs.release` env-gated (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). `release.yml` يفكّ `KEYSTORE_BASE64` ويبني release + debug وينشرهم على الـ Release. **ممنوع** وضع المفتاح/السر في الريبو.
4. **الـ sub-agents:** أي جولة استعادة/تطوير جديدة: parent يكتب الـ foundation (entities/DAOs/repos/DI/migration/Navigation) ويحجز الملفات المشتركة؛ الأطفال يكتبون ملفات منفصلة ويبلغون أسماء الرموز؛ parent يربط.
5. **أخطاء Kotlin/Compose المتكررة (بدون compiler محلي):** `by` delegate لازم `import androidx.compose.runtime.getValue` · `Alignment` import · await/suspend داخل coroutine scope · `@OptIn(ExperimentalMaterial3Api::class)` لـ TopAppBar/DatePicker · `android.provider.Telephony.Sms.Intents.getMessagesFromIntent` · `import kotlin.math.abs` · `Array<List<T>>.flatten()` مش موجودة → `flatMap { it }`.
6. **اختبارات الأطفال:** لو unit test فشل بعد أول CI، راجعه مقابل السلوك القديم قبل ما تعدّل الكود (غالبًا التوقع غلط).
7. **README/المقارنة:** أي جولة تضيف شاشة/ميزة → حدّث `docs/FEATURE-COMPARISON.md` (جولات + جداول) و`CHANGELOG.md`.

## القرارات المهمة

- **PageColors** تُخزّن في `AppPreferences.pageColors` (DataStore JSON) وتُطبّق عبر `presentation/components/PageTheme.kt` (`rememberPageColor` / `rememberPageBackground` / `pageOnColor`).
- **Home tiles** `HomeTileEntity` (id, type, title, refId, iconPath, iconRes, position, locked) — الـ fixed: `fix_alahli/fix_central/fix_we/fix_etisalat/fix_vodafone/fix_request`. بنك جديد → `refId = bank_<uuid>` + BankCard Debit + يفتح `bank_template/{refId}`.
- **Op modes/months:** `OpLineEngine` + `op_modes`/`op_months` (id = `owner|opKey`, opKey = `dateTime|%.2f|type`).
- **Sched notifications:** `SchedWorker` (WorkManager 15m، `FloosyApp.onCreate` enqueue) + `SmsIgnore` keys prefix `sched_done:`.
- **Badges:** `BadgeEngine` + `BadgeViewModel` + `LauncherBadge` (OEM broadcasts) + إشعار `setNumber`.
- **النسخ الاحتياطي:** `BackupManager` JSON (19 جدول + prefs + images base64 + SMS اختياري) و`BackupScope` (10 نطاقات).

## ملفات أساسية

| الملف | الدور |
|---|---|
| `docs/FEATURE-COMPARISON.md` | قبل/بعد لكل الشاشات والميزات والداتا (جولات 0→14) |
| `MEMORY.md` | ذاكرة المشروع (قرارات + تاريخ) |
| `CHANGELOG.md` | سجل الإصدارات والجولات |
| `app/build.gradle.kts` | deps + signingConfigs |
| `.github/workflows/android-build.yml` / `release.yml` | CI / نشر الإصدار |
