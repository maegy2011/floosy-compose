# CHANGELOG — Floosy Compose

## v2.0.0 — 2026-12-17

**نسخة كاملة: كل شاشات وميزات `floosy-app` (Java v1.1.341) اتنقلت لـ Kotlin/Compose.**

### أبرز ما تم
- **الشاشات:** Splash · Home (CardDeck + tiles + edit + badge) · BankAhli · BankTemplate · Central (+Editor) · CardDetail/Editor · VisaCards/Editor · VisaMonths · Installments (+Editor) · Salary (+SalaryNote) · Requests/Settings · Settings · Backup · PageColors · SmsRules · BalanceAlerts · NearMiss · SmsIgnore · SmsClassify · PageSettings · IconPage.
- **المحركات (9):** InstallmentEngine, CentralEngine, VisaMonthEngine, RequestEngine, RuleTemplateEngine, BadgeEngine, OpLineEngine, SchedNotifyEngine, BankAhliEngine.
- **البيانات:** Room v5 (22 entity/DAO) + DataStore + ترحيل SharedPreferences القديمة (MigrationManager + LegacyCleanup).
- **الخلفية:** SmsReceiver (قواعد + تنبيهات + near-miss) · SchedWorker (WorkManager) · MigrationWorker · LauncherBadge.
- **النسخ الاحتياطي:** JSON 19 جدول + prefs + صور base64 + SMS + 10 نطاقات.
- **CI/CD:** Android CI (build + 195 tests) + Release workflow (توقيع بمفتاح جديد، نشر release+debug).

### إصلاحات
- `VisaMonthViewModel` استخدم `monthOpRepository.getByCard`.
- 4 اختبارات: توقعات OpLineEngine / RuleTemplateEngine / CentralEngine.
- `RuleTemplateEngine.template` يحفظ `#` الأخيرة.

## v1.0.2
- نسخة أولى بعد الترحيل الأولي (CRUD أساسي + جدول بيانات Room v1 + Debug APK غير موقّع).
