# فلوسي فين — Floosy Compose

تطبيق أندرويد عربي (RTL) لإدارة الحسابات البنكية والمعاملات المالية من رسائل SMS، الأقساط، الرواتب، البنك المركزي، والريكوستات.
نسخة **Kotlin + Jetpack Compose + Material 3**.

> **الخلفية:** النسخة الأصلية كانت Java/XML/SharedPreferences (`floosy-app` v1.1.341).
> دي النسخة الجديدة **v2.0.0** بـ Kotlin/Compose/Room/Hilt بعد نقل واستعادة كل الشاشات والميزات والوظائف.
> المقارنة الكاملة قبل/بعد: [docs/FEATURE-COMPARISON.md](docs/FEATURE-COMPARISON.md)

## 📦 التنزيل

آخر إصدار: [GitHub Releases](https://github.com/maegy2011/floosy-compose/releases)

- `app-release.apk` — نسخة الإصدار موقّعة بمفتاح الإصدار
- `app-debug.apk` — نسخة التطوير

## ✨ الميزات

| المجال | التفاصيل |
|---|---|
| الرئيسية | كارت بطل قابل للسحب (CardDeck) + شبكة أقسام 3 أعمدة باللوجوهات الرسمية + وضع تعديل (حذف/ترتيب/تسمية/أيقونة) + إضافة خدمة + بادج الريكوست |
| كروت البنك / البنك الأهلي | رصيد، فواتير، حركات يدوية، مصاريف إدارية وتحويل، صور كروت + قص الصور (CropStudio)، رصيد بداية، قواعد رسائل SMS، حساب جديد (Bank Clone) |
| كروت الفيزا | كروت، صور، كشوف شهرية محفوظة (VisaMonthStore) + نقل سطر لشهر تاني |
| التقسيط | محرك أقساط (ثابت/متناقص)، جدولة تلقائية (settle)، تحذير شهور المرتب الناقصة، تسجيل Posted |
| الراتب | جدول شهري + ملاحظة لكل شهر |
| البنك المركزي | جدول شهري (سابق/تالي)، رصيد سابق، قواعد خصم/إضافة، حركات يدوية، رصيد افتتاحي |
| الريكوست | تنبيهات من الرسايل، حد أدنى للرصيد (بمُنتقي بنك/حساب + اتجاه الحد)، قوالب، تنبيهات مجدولة (WorkManager) |
| قواعد SMS | مطابقة القوالب (#)، معاينة عدد المطابق، قالب تلقائي، NearMiss (قبول كقاعدة / تجاهل)، تجاهل، تصنيف المرسلين |
| النسخ الاحتياطي | JSON لكل الجداول (19) + إعدادات + صور (base64) + SMS (اختياري) — مع نطاقات اختيارية (10 scopes) |
| الإعدادات | الوضع الداكن، ألوان الصفحات (تُطبَّق على الهيدر والخلفية)، أذونات SMS |
| تلقائي | مستلم SMS (قواعد + تنبيهات رصيد + NearMiss)، شارة إشعارات + LauncherBadge، LegacyCleanup (IslandsWipe) |
| الترحيل | قراءة SharedPreferences القديمة ونقلها لـ Room تلقائيًا |

## 🏗️ التقنيات

- **Kotlin 2.1.21** · **Jetpack Compose** (BOM 2024.10.00) · **Material 3**
- **Navigation Compose 2.5.1** · **Hilt 2.56.2** · **Room 2.7.2 (v5)** · **DataStore** · **WorkManager 2.9.0**
- **Coroutines/StateFlow** · **Coil 3** · Gradle 8.11.1 · AGP 8.7.3 · JDK 17
- `minSdk 28` · `targetSdk 35` · `applicationId com.amr.floosy`

## 🏗️ البناء

### GitHub Actions (المسار المعتمد)

| الحدث | الـ workflow | الناتج |
|---|---|---|
| push / PR على `main` | `.github/workflows/android-build.yml` | `assembleDebug` + كل unit tests + artifact |
| tag `v*` | `.github/workflows/release.yml` | release موقّع + debug → GitHub Release |

### محليًا

```bash
./gradlew assembleDebug     # debug APK
./gradlew test              # unit tests
./gradlew assembleRelease   # يحتاج KEYSTORE_PATH/PASSWORD env لتوقيع الإصدار
```

### توقيع الإصدار (CI)

الـ workflow يفكّ `KEYSTORE_BASE64` (GitHub Secret) لملف jks، ويبني release موقّع عبر `signingConfigs.release` (env-gated):
`KEYSTORE_PATH` · `KEYSTORE_PASSWORD` · `KEY_ALIAS` · `KEY_PASSWORD`.

## 🗂️ هيكل المشروع

```
app/src/main/java/com/amr/floosy/
├── MainActivity.kt · FloosyApp.kt
├── data/            # Room (22 entity + DAO) · repositories · sms · backup · settings · notification · migration
├── domain/          # models · repository interfaces · engine (9 محركات نقية)
├── presentation/    # navigation · theme · components · screens (14 package) · viewmodel
app/src/main/res/    # drawable-nodpi (لوجوهات البنوك) · drawable (ic_new_*)
docs/                # FEATURE-COMPARISON.md
.github/workflows/   # android-build.yml · release.yml
```

## 🧪 الاختبارات

14 ملف JUnit4 تغطي المحركات النقية (InstallmentEngine, CentralEngine, VisaMonthEngine, RequestEngine,
RuleTemplateEngine, BadgeEngine, OpLineEngine, SchedNotifyEngine, BankAhliEngine) + SmsRuleMatcher + SmsParser
+ ViewModels + LegacyParsers.

```bash
./gradlew test
```

## 📚 المستندات

- [docs/FEATURE-COMPARISON.md](docs/FEATURE-COMPARISON.md) — المقارنة الكاملة قبل/بعد (جولات 0→14)
- [AGENTS.md](AGENTS.md) — قاعدة معرفة المشروع للوكلاء
- [MEMORY.md](MEMORY.md) — ذاكرة المشروع (قرارات + تاريخ)
- [CHANGELOG.md](CHANGELOG.md) — سجل التغييرات

## 📄 الترخيص

AmrAdel@2026 — للاستخدام الشخصي.
