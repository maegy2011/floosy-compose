# CHANGELOG — Floosy Compose

## v2.2.0 — 2026-12-17

**جولة 19: إغلاق فجوات تدقيق الجولة 18 (الترحيل المفهرس + الـruntime).**

- **ترحيل بيانات القديم (حرج):** `LegacyIndexedParsers` + مرحلة `migrated_v3` — كروت البنك/الحركات/الأقساط/المنزّل/المرتبات/السنترال/المصاريف/التحويل/الافتتاحي/أوضاع السطور/تجاوزات الشهور/البلاطات/ألوان الصفحات/نصوص الكروت/جدول السنة + 16 اختبار JVM.
- **حذف الكارت cascade** للبنك والفيزا.
- **الحد الأدنى للرصيد** بالرصيد الحقيقي + **شارة موحدة** (ريكوست + مجدول + حد أدنى).
- **تنبيهات الأرصدة** داخل شاشات البنوك + **رصيد الديبت** الشهري والسابق.
- **الرئيسية:** تبديل قائمة/شبكة · **الريكوست:** purge أقدم من 30 يوم · **الأهلي:** شارة الرسايل الجديدة في العنوان.
- **بيانات البنك الكاملة:** اسم/أيقونة/صور/أرقام (بتأكيد)/مسح/حذف/إرجاع افتراضي · **إعدادات الريكوست:** كارت تنبيهات الأرصدة.

## v2.1.0 — 2026-12-17

**جولات الاستعادة العميقة (15 → 18): جرد كامل لكل شاشة ومقارنتها بالقديم + إغلاق الفجوات.**

### أبرز ما تم
- **جرد الشاشات:** `docs/SCREEN-INVENTORY.md` — 12 Activity و26 Route + جرد تفصيلي لكل عنصر قديم ومقارنته بالجديدة.
- **جولة 16 (جرد):** تأكيدات الحذف/الاسترجاع، تثبيت رسائل الريكوست، كارت تنبيهات الأرصدة، منتقي التاريخ/الوقت، تعديل القواعد + معاينة إلزامية، صف المراجعة، ملخص السنة وجدول 12 شهر للمرتب، استيراد بيانات الصفحة (باك اب النطاق)، قص دائري للأيقونة، Bottom Sheet إضافة الخدمة، قائمة الضغط المطول على البلاطة، السحب الأفقي لتبديل شهر المركزي، كبسولة الشهر، صف الخطأ، نافذة نص الرسالة.
- **جولة 17 (عرض/بيانات):** رصيد/مديونية شهرية للأهلي وقالب البنك بمحرك كامل، شارات البنوك، TilePurge، قاعدة المركزي من SMS + الأقساط + تعديل الحركات والقواعد، مديونية الفيزا والرصيد الحالي، upsert المرتب حسب الشهر، كارت التقسيط المدمج، `installments?cardId=`, وضع العرض الثلاثي، تصفير شارة الريكوست، عدّادات القواعد + معاينة الرسائل، نص القاعدة في NearMiss، إشعارات بـPendingIntent، احترام SmsIgnore، سقف near-miss، LegacyCleanup في FloosyApp.
- **جولة 18 (عمق):** حذف فعلي (AdminFee/TransferFee/SmsRule) + `BankTile` (Room **v6** + migration) + تعديل بيانات البنك، `ThemeMode` في PageTheme/Backup/Migration، مرحلة ترحيل `migrated_v2`، ربط `SmsCutoff`، طلب إذن RECEIVE_SMS، ربط زر «رسايل محتاجة مراجعة»، `CentralEngine.needMonth`، منتقي الوقت، تدقيق 23 كلاس مساعدة + `ColorWheel`.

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
