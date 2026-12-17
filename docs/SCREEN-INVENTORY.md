# جرد الشاشات: القديم (Java) مقابل الجديد (Kotlin/Compose)

> لكل شاشة قديمة: كل عناصرها (أزرار · قوائم داخلية · حوارات · أقسام · كروت) ومقارنتها بالجديدة.
> رموز الحالة: ✅ موجود في الجديدة · 🟡 كان ناقص واتنفذ · ⛔ غير ممكن/مقصود.

## الشاشات القديمة (12 Activity) ↔ الجديدة (26 Route)

| # | الشاشة القديمة (Java) | المقابل الجديد (Kotlin) | Route |
|---|---|---|---|
| 1 | `SplashActivity` | `presentation/screens/splash/SplashScreen.kt` | `splash` |
| 2 | `MainActivity` (الرئيسية + البلاطات + CardDeck) | `presentation/screens/home/HomeScreen.kt` | `home` |
| 3 | `BankAhliActivity` | `presentation/screens/bankahli/BankAhliScreen.kt` | `bank_ahli` |
| 4 | `BankTemplateActivity` | `presentation/screens/banktemplate/BankTemplateScreen.kt` | `bank_template/{bankId}` |
| 5 | `CentralBankActivity` | `presentation/screens/central/CentralScreen.kt` | `central` |
| 6 | `CentralSettingsActivity` | `presentation/screens/pagesettings/PageSettingsScreen.kt` (central) | `page_settings/central` |
| 7 | `RequestActivity` | `presentation/screens/requests/RequestsScreen.kt` | `requests` |
| 8 | `RequestSettingsActivity` | `presentation/screens/requests/RequestSettingsScreen.kt` | `request_settings` |
| 9 | `SettingsActivity` | `presentation/screens/settings/SettingsScreen.kt` | `settings` |
| 10 | `PageSettingsActivity` | `presentation/screens/pagesettings/PageSettingsScreen.kt` | `page_settings/{pageKey}` |
| 11 | `IconPageActivity` | `presentation/screens/iconpage/IconPageScreen.kt` | `icon_page/{iconKey}` |
| 12 | `CropStudioActivity` | `presentation/components/CropStudio.kt` | (component) |
| — | بطاقات بنكية (`BankCardsStore` + محررات الصفحة) | `presentation/screens/bankcards/*` | `bank_cards`, `card_detail/{id}`, `card_editor/{id}` |
| — | الفيزا (`VisaMonthStore`) | `presentation/screens/visacards/*` | `visa_cards`, `visa_card_editor/{id}`, `visa_months/{id}` |
| — | الأقساط (`InstallmentStore`) | `presentation/screens/installments/*` | `installments`, editor |
| — | المرتب (`SalaryStore`) | `presentation/screens/salary/*` | `salary` |
| — | النسخ الاحتياطي (`BackupHelper`/`Scope*`) | `presentation/screens/settings/BackupScreen.kt` | `backup` |
| — | ألوان الصفحات (`PageColors`) | `presentation/screens/settings/PageColorsScreen.kt` | `page_colors` |
| — | تنبيهات الأرصدة (`BalanceAlertsUi`) | `presentation/screens/sms/BalanceAlertsScreen.kt` | `balance_alerts` |
| — | الرسائل القريبة (`NearMissStore`) | `presentation/screens/sms/NearMissScreen.kt` | `near_miss` |
| — | تجاهل SMS (`SmsIgnore`) | `presentation/screens/sms/SmsIgnoreScreen.kt` | `sms_ignore` |
| — | تصنيف المرسلين | `presentation/screens/settings/SmsClassifyScreen.kt` | `sms_classify` |
| — | قواعد الرسائل (`RulesCardUi`) | `presentation/screens/sms/SmsRulesScreen.kt` | `sms_rules/{cardId}` |

## الجرد التفصيلي (جولة 16)

يُملأ بالتفصيل لكل شاشة: العنصر القديم ← حالته في الجديدة ← ما تم تنفيذه.

### 1) الرئيسية · السبلاش · الأيقونة · القص (جولة 16)

| الشاشة | العنصر القديم | الحالة في الجديدة | ما تم |
|---|---|---|---|
| Home | زر الشبكة في الهيدر | كان ناقص جزئيًا | يمرر لقسم «الأقسام» بـ`onGloballyPositioned` |
| Home | كارت البطل (CardDeck + نقاط + حالة فارغة) | ✅ | — |
| Home | بلاطات 3 أعمدة + بلاطات WE/Etisalat/Vodafone | كان ناقص | توجيه `icon_page/ic_new_*` |
| Home | الضغط المطول (Haptic) + قائمة «تحريك / حذف» | كان ناقص | `combinedClickable` + حوار + `BackHandler` |
| Home | حذف البنك فقط + رسالة «غير قابل للحذف» | كان ناقص | مقصور على `TYPE_BANK` + Snackbar |
| Home | تأكيد حذف البنك بنصه الخاص | كان ناقص | نص خاص |
| Home | `TilePurge` (صور/تنبيهات/سجل البنك مع البلاطة) | ⛔ (محتاج VM) | مُبلَّغ |
| Home | شارات البنوك + شارة الريكوست (نبضة + وصف) | كان ناقص جزئيًا | نبضة + contentDescription للريكوست؛ شارات البنوك مُبلَّغة |
| Home | Bottom Sheet إضافة الخدمة (5 فئات + «قريبًا») | كان ناقص | `ModalBottomSheet` بالفئات الخمس |
| Home | استنساخ بنك جديد وفتح القالب فورًا | ⛔ (VM لا يرجع refId) | مُبلَّغ |
| Home | سطر التوقيع `AmrAdel@2026 · V{versionName}` | كان ناقص | قراءة versionName من الحزمة |
| Splash | صورة ملء الشاشة + edge-to-edge | ✅ | — |
| Splash | سطر التوقيع + V{versionName} | كان ناقص | أُضيف ديناميكيًا |
| Splash | مهلة 1500ms | كان 1200ms | ضُبطت 1500ms |
| IconPage | لون الصفحة للخلفية والهيدر | كان ناقص | `rememberPageColor/Background` |
| IconPage | زر ⋮ لفتح إعدادات الصفحة | كان ناقص | أُضيف `onSettings` (يحتاج ربطه من Navigation) |
| IconPage | كارت بحد أقصى 180dp + نص «→ رجوع» | كان جزئيًا | 180dp + النص + تمرير |
| CropStudio | وضعان: مستطيل كارت 1.586 + دائرة أيقونة 512 بشفافية | كان ناقص | `CropBitmapOps.circleMask` + إطار دائري |
| CropStudio | شريط أدوات: اختيار/حذف/تدوير 90°/حفظ | كان ناقص جزئيًا | زر حذف `onDelete` + عنوان حسب الوضع |

### 2) البنوك · المركزي · إعدادات الصفحة (جولة 16)

| الشاشة | العنصر القديم | الحالة في الجديدة | ما تم |
|---|---|---|---|
| BankAhli | زر ⋮ لفتح إعدادات البنك | كان ناقص | زر في TopAppBar → `page_settings/ahli` |
| BankAhli | حالة تحميل/خطأ مع «حاول مرة تانية» | كان ناقص | Row تحميل + نص خطأ + زر إعادة |
| BankAhli | فراغ «لا توجد كروت» + سطر إرشادي | كان ناقص | سطر إرشادي |
| BankAhli | `RefreshRow` · معرض الكروت + النقاط | ✅ | — |
| BankAhli | رسالة الشهور الناقصة `gaps` | كان ناقص | داخل الكارت |
| BankAhli | الرصيد الحالي = الإجمالي المحسوب | كان ناقص | `totalsByCard` |
| BankAhli | «المصروفات» للمدفوع مقدمًا | كان ناقص | مصروفات الشهر (مجموع السالب) |
| BankAhli | كبسولة الشهر (سابق/تالي) | كان ناقص | `MonthCapsule` + فلترة الجدول |
| BankAhli | الرصيد السابق والمديونية الشهريان | ⛔ (VM لا يمرر `balancesByMonth/debtByMonth`) | مُبلَّغ |
| BankAhli | جدول 5 أعمدة + صف خطأ أحمر + خلية المرسل (🔁/💬) + نافذة نص الرسالة | كان ناقص | `ErrorOpRow` + `senderCell` + AlertDialog |
| BankAhli | قائمة وضع السطر «ت مدفوع مقدما» (عرض/إخفاء) | كان ناقص | `OpLineMenu` + `OpModeViewModel` + «—» |
| BankAhli | نافذة الفيزا لنقل الشهر (🔀) | ⛔ | التنقل عبر `VisaMonthsScreen` |
| BankAhli | طي العمليات من خانة الرصيد | ✅ | — |
| BankAhli | عدّاد الرسايل الجديدة (badge) | ⛔ | مُبلَّغ |
| BankAhli | عنوان/أيقونة البنك من `BankTileStore` | ⛔ (VM لا يوفرها) | مُبلَّغ |
| BankTemplate | زر ⋮ لإعدادات البنك | كان ناقص | أُضيف |
| BankTemplate | `RefreshRow` و`BalanceBox` + فراغ إرشادي | كان ناقص | أُضيفوا |
| BankTemplate | تشغيل `BankAhliEngine` كامل (SMS/أقساط/إجمالي) | ⛔ (VM لا يشغّل المحرك) | مُبلَّغ |
| Central | `RefreshRow` مع كبسولة الشهر | كان ناقص | `MonthCapsule` |
| Central | السحب الأفقي لتبديل الشهر | كان ناقص | `detectHorizontalDragGestures` |
| Central | تنبيه «برجاء تسجيل مرتب شهر X» باسم الشهر | كان ناقص | اسم الشهر من `CentralEngine.MONTHS` |
| Central | جدول عمليات الرسايل بالقواعد + الأقساط + صف خطأ + نص رسالة | ⛔ (VM لا يطابق SMS) | مُبلَّغ |
| Central | إضافة حركة يدوية / حذف بتأكيد / تعديل | كان ناقص تأكيد الحذف | تأكيد «تمسح الحركة دي؟»؛ التعديل ⛔ |
| Central | قواعد الرسائل (عدّادات/تعديل/نوع/🔴) | كان ناقص تأكيد الحذف | تأكيد؛ الباقي ⛔ |
| Central | تنبيه الفوترة + تنبيهات الأرصدة + تنبيه أقساط | ⛔ | مُبلَّغ |
| CentralCardEditor | حذف قاعدة بتأكيد | كان ناقص | تأكيد |
| PageSettings | كارت باك اب (تصدير/استيراد/استعراض) | ✅ | — |
| PageSettings | قائمة الكروت + تعديل | ✅ | — |
| PageSettings | عدد قواعد الرسائل في العنوان + تأكيد الحذف | كان ناقص | أُضيف |
| PageSettings | 🔴 near-miss + معاينة مطابق + تعديل قاعدة | ⛔ | مُبلَّغ |
| PageSettings | كارت بيانات البنك (اسم/أيقونة/حسابات/حذف) + زر + لإضافة كارت | ⛔ | مُبلَّغ |
| PageSettings | الفوترة/المديونية/المصاريف الإدارية/التحويل/الرصيد الافتتاحي | ✅ (داخل CardDetail/CardEditor) | — |

### 3) الإعدادات · الريكوست · الرسائل (جولة 16)

| الشاشة | العنصر القديم | الحالة في الجديدة | ما تم |
|---|---|---|---|
| Settings | كارت «سنترال — كشف التحويلات» | كان ناقص | كارت + زر → `central` |
| Settings | نسخ احتياطي: تصدير/استيراد | ✅ | — |
| Settings | زر «استعراض» لملف نسخة | كان ناقص | `readSummary` + AlertDialog |
| Settings | مسار آخر ملف نسخة | ⛔ (SAF) | مُبلَّغ |
| Settings | وضع العرض 3 خيارات (تلقائي/نهاري/ليلي) | ⛔ (AppPreferences boolean) | مُبلَّغ |
| Settings | ألوان الصفحات + إعادة تعيين | ✅ | — |
| Settings | نافذة لون مخصص (#RRGGBB + معاينة + حذف) | كان ناقص | أُضيفت |
| Settings | جدول تصنيف المرسلين | ✅ | — |
| Request | زر «تم» مع تأكيد «تعليم كمنفذ؟» | كان ناقص | تأكيد |
| Request | كارت «تنبيه الأرصدة» | كان ناقص | كارت من `BalanceAlertViewModel` |
| Request | تثبيت الرسالة 📌 + ترتيب + وسم «مثبتة» | كان ناقص | `req_pin` prefs + ترتيب |
| Request | مسح مع تأكيد «تمسح الرسالة دي وتتجاهلها؟» | كان ناقص | تأكيد |
| Request | تصفير الشارة/setSeen عند الفتح | ⛔ (VM) | مُبلَّغ |
| Request | صفحات 20 لكل صفحة | ⛔ (LazyColumn) | اختلاف تصميمي |
| RequestSettings | تنبيهات الأرصدة (بنك/حساب/حد بإشارة) | ✅ | + تطبيع الأرقام العربية |
| RequestSettings | حذف قالب بتأكيد «تمسح الفورمة دي؟» | كان ناقص | تأكيد |
| RequestSettings | كارت التنبيهات المجدولة: طي/فتح | كان ناقص | زر عرض/إخفاء |
| RequestSettings | منتقي تاريخ/وقت للتنبيه | كان نصًا يدويًا | DatePicker + TimePicker |
| RequestSettings | كارت باك اب نطاق الريكوست | كان ناقص | كارت 3 أزرار عبر `BackupViewModel` |
| BalanceAlerts | منتقي بنك/حساب + حد بإشارة + حذف | ✅ | — |
| SmsRules | تعديل قاعدة موجودة (نص + نوع) | كان ناقص | حوار تعديل |
| SmsRules | حذف قاعدة بتأكيد | كان ناقص | تأكيد |
| SmsRules | معاينة إلزامية قبل الإضافة | كان ناقص | زر الإضافة معطّل حتى تطابق المعاينة |
| SmsRules | عدّاد مطابق/غير مطابق لكل قاعدة + قائمة المعاينة | ⛔ (VM) | مُبلَّغ |
| SmsRules | صف «رسايل محتاجة مراجعة (n)» للانتقال | ⛔ (Navigation) | مُبلَّغ |
| NearMiss | عدد العناصر في العنوان | كان ناقص | أُضيف |
| NearMiss | «كانت هتمسك: {نص القاعدة}» | ⛔ (VM) | مُبلَّغ |
| NearMiss | قبول كقاعدة / تجاهل / حذف الكل | ✅ | — |

### 4) الكروت · الفيزا · الأقساط · المرتب (جولة 16)

| الشاشة | العنصر القديم | الحالة في الجديدة | ما تم |
|---|---|---|---|
| كروت البنك | زر إضافة كارت (route `card_editor/null` كان يُقرأ كنص) | 🟡 Bug | تصحيح `cardId == "null"` ككارت جديد |
| كروت البنك | حذف الكارت بتأكيد «تمسح X ببياناته وحركاته؟» | كان ناقص | حوار تأكيد قبل الحذف |
| كروت البنك | بطاقة القائمة + حالة الفراغ + الإضافة | ✅ | — |
| CardDetail | حذف الكارت بتأكيد في شريط التفاصيل | جزئي | أُضيف |
| CardEditor | رصيد الفترة بأزرار إشارة +/− | كان ناقص | أزرار +/− في محرر الكارت والفيزا |
| CardEditor | «مسح الفوترة» (تصفير التاريخ/الرصيد/القالب) بتأكيد | كان ناقص | زر + تأكيد |
| CardEditor | قالب رسالة المديونية (DebtTemplate) | كان ناقص | حقل للفيزا + حفظ/مسح عبر `DebtTemplateRepository` |
| CardEditor | الفوترة للفيزا فقط والافتتاحي للديبت/المدفوع | جزئي | حجب الافتتاحي عن الفيزا |
| CardEditor | مصاريف إدارية / تحويل / رصيد افتتاحي / قواعد رسائل / حركات | ✅ | — |
| CardEditor | إشارة +/− في نموذج الحركة اليدوية | كان ناقص | أُضيفت |
| CardDetail | تعديل حركة يدوية (مبلغ + غرض) | كان ناقص | أيقونة تعديل + حوار |
| CardDetail | حذف حركة يدوية بتأكيد | كان ناقص | أيقونة حذف + تأكيد |
| CardDetail | كارت التقسيط المدمج لصاحب `A_<id>` | ⛔ (يحتاج `cardId` في Route) | مُبلَّغ |
| VisaCards | Add/Edit (route `visa_card_editor/null`) | 🟡 Bug | تصحيح `cardId == "null"` |
| VisaCards | حذف كارت فيزا بتأكيد | كان ناقص | تأكيد |
| VisaMonths | كبسولة الشهر + الملخص + صفوف + OpLineMenu + نقل الشهر | ✅ | — |
| VisaMonths | حوار نص الرسالة (مرسل/حساب/تاريخ/نوع/منقولة/مبلغ/نص + نقل/إرجاع) | كان ناقص | الضغط على الصف يفتح الحوار |
| VisaMonths | صندوق المديونية والرصيد الحالي | ⛔ (المحرك/VM لا يحمل debt) | مُبلَّغ |
| Installments | النموذج بكل الحقول + التناقص + يوم المرتب + التعديل/الحذف/التسديد | ✅ | — |
| Installments | قبول مبلغ صفر عمدًا | كان ناقص | السماح بالصفر في `validate` |
| Salary | ملخص السنة + إجمالي + كبسولة السنة + عدّاد المعلّق | كان ناقص | كارت ملخص سنة |
| Salary | جدول 12 شهر (شهر/تاريخ/مرتب/ملاحظة/حذف) | كان ناقص | `SalaryYearTable` |
| Salary | زر ملاحظة لكل شهر + مؤشر وجودها | كان ناقص | لكل صف + مؤشر |
| Salary | وضع تعديل الجدول الجماعي وحفظ سنة كاملة بتأكيد | كان ناقص | حوار «تعديل جدول سنة» |
| Salary | حذف مرتب شهر بتأكيد | جزئي | زر حذف لكل صف |
| Salary | upsert حسب الشهر (منع تكرار سجل الشهر) | ⛔ (VM) | مُبلَّغ |

## الفجوات المفتوحة (تحتاج ViewModel / Navigation / بيانات)

1. `BankAhliViewModel`: `balancesByMonth`/`debtByMonth` (الرصيد السابق/المديونية الشهرية) + شارة الرسايل الجديدة + عنوان/أيقونة البنك.
2. `BankTemplateViewModel`: تشغيل `BankAhliEngine` كامل (SMS/أقساط/مصاريف/إجمالي).
3. `CentralViewModel`: مطابقة رسايل القواعد داخل الجدول + الأقساط + نافذة نص الرسالة + `updateManual`/`updateRule`.
4. `PageSettingsViewModel`: إضافة/حذف كارت للصفحة + بيانات `BankTile` (اسم/أيقونة/حسابات) + near-miss + `updateRule`.
5. `VisaMonthEngine/ViewModel`: المديونية وصندوقها وحساب الرصيد الحالي.
6. `HomeViewModel`: `TilePurge` (حذف صور/تنبيهات/سجل البنك) + إرجاع `refId` عند إنشاء بنك + شارات البنوك.
7. `SettingsViewModel/AppPreferences`: وضع العرض الثلاثي (تلقائي/نهاري/ليلي) + مسار آخر ملف نسخة.
8. `RequestViewModel`: `setSeen`/تصفير الشارة + صفحات 20.
9. `SmsRulesViewModel`: عدّاد مطابق/غير مطابق لكل قاعدة + قائمة معاينة.
10. `NearMissViewModel`: نص القاعدة المرتبطة («كانت هتمسك») + فتح تعديلها.
11. `Navigation.kt`: تمرير `cardId` لمسار `installments` + ربط `onSettings` في `IconPageScreen` + زر «رسايل محتاجة مراجعة (n)».
12. `SalaryViewModel.addOrUpdate`: توحيد حسب الشهر (منع تكرار نفس الشهر).

### 5) إغلاق الفجوات السابقة — جولة 17 (ViewModels/Navigation/بيانات)

| المحور | الفجوة القديمة | ما تم |
|---|---|---|
| الأهلي | رصيد سابق/مديونية شهرية (`balancesByMonth/debtByMonth`) | `BankAhliExtrasViewModel` + `calculateBankOps` — يعرض «رصيد شهر YYYY-MM» و«الرصيد السابق» للديبت/مدفوع مقدمًا و«مديونية الشهر» للفيزا |
| الأهلي | عنوان/أيقونة البنك من البلاطة | `title/iconPath` من بلاطة الرئيسية + أيقونة بجانب العنوان |
| الأهلي | شارة الرسايل الجديدة | `BadgeViewModel.bankBadges` (عدّ عمليات SMS الأحدث من `seen`) + `markBankSeen` |
| قالب البنك | محرك ناقص (كان لا يشغّل `BankAhliEngine`) | القالب يشتغل بنفس محرك الأهلي كامل (عمليات/إجمالي/شهور ناقصة/كبسولة شهر/صفوف خطأ/نص رسالة/وضع السطر) |
| الرئيسية | `TilePurge` | حذف البنك: الحركات + القواعد + الافتتاحي + الصور + تصفير المصاريف + تنبيهات الأرصدة + الكروت + البلاطة |
| الرئيسية | `addTile` لا يرجع `refId` | يرجع `refId` والـ`HomeScreen` تفتح `bank_template/{refId}` تلقائيًا |
| الرئيسية | شارات البنوك | تظهر على كل بلاطة بنك (سقف 99+ مع وصف) |
| المركزي | مطابقة رسائل القواعد | `CentralEngine.smsOps` + صف خطأ ⚠ + نافذة نص الرسالة |
| المركزي | الأقساط | `InstallmentPosted` لنطاق `C_main` + `InstallmentEngine.settle` + دمج في الجدول |
| المركزي | أول شهر/الشهر الحالي + اسم الشهر | `firstMonth/currentMonth/previousLabel` |
| المركزي | تحذير المرتب الناقص + قالب الريكوست | `salaryGapsMessage` + `ensureSalaryRequest` |
| المركزي | إشعار الفوترة + تنبيهات الأرصدة | `NoticeRow(SmsCutoff.notice())` + `alertHit` وكارت تنبيهات |
| المركزي | عدّادات القواعد + تعديل + 🔴 | مطابق/غير مطابق + `updateRule` + `NearMiss` |
| المركزي | تعديل حركة يدوية | `updateManual` + زر تعديل + حوار |
| إعدادات الصفحة | إضافة/حذف كارت | `addCard(bankId)` + `deleteCard` بتأكيد |
| إعدادات الصفحة | بيانات البنك (اسم/أيقونة/حسابات) | `BankTileInfo` من prefs القديمة + دمج الكروت |
| إعدادات الصفحة | near-miss وpreview | `nearMissByScope` + `ruleStats` + `updateRule` |
| الفيزا | صندوق المديونية + الرصيد الحالي | `VisaMonthEngine.debtForMonth/currentBalance` + صفّان في الملخص |
| المرتب | upsert حسب الشهر | `SalaryViewModel.addOrUpdate` سوّى حسب السنة+الشهر |
| تفاصيل الكارت | كارت التقسيط المدمج | `InstallmentCardSection` (قابل للطي + تنبيه المرتب + صفوف + حذف) |
| Navigation | `installments` بلا cardId + زر ⋮ الأيقونة | `installments?cardId={id}` + ربط `IconPage.onSettings` |
| الإعدادات | وضع العرض الثلاثي | `ThemeMode` (AUTO/LIGHT/DARK) في `AppPreferences` + `FloosyTheme` + 3 اختيارات |
| الإعدادات | آخر ملف نسخة | `lastBackup` في `BackupUiState` + سطر في الشاشة |
| الريكوست | تصفير الشارة/Seen | `setSeen/setBadge/refreshBadge` + استدعاء عند فتح الشاشة |
| قواعد الرسائل | عدّادات + معاينة + صف المراجعة | `ruleCounts` + `openPreview` + صف «رسايل محتاجة مراجعة (n)» (يحتاج تمرير `onNavigate` من Navigation) |
| NearMiss | نص القاعدة + تعديلها | `rulesById` + «كانت هتمسك: …» + نافذة تعديل |
| مستقبل SMS | احترام SmsIgnore + سقف near-miss 50 + ترتيب SmsCutoff | تم في `SmsReceiver/SmsCutoff/SmsPerm` |
| الإشعارات | PendingIntent + معرّفات ثابتة + عدم تسجيل done إلا بعد النشر | تم في `FloosyNotifications/SchedWorker` |
| FloosyApp | تهيئة القنوات + IslandsWipe | `ensureChannels` + `LegacyCleanup.runOnce` |
| تصنيف SMS | أرقام عربية/EGP/خصم/إيداع | `SmsParser` موحّد |

### فجوات متبقية بعد جولة 17

1. `BankTileStore` لا كيان Room له → تعديل/حذف حسابات البنك في كارت بيانات البنك غير منفذ (قراءة فقط).
2. `AdminFeeRepository`/`TransferFeeRepository` لا `delete` → التصفير بدل الحذف.
3. `SmsRulesScreen` صف «رسايل محتاجة مراجعة» يحتاج تمرير `onNavigate` من `Navigation.kt`.
4. `PageTheme` بيحسب الوضع الليلي من النظام بدل `ThemeMode` اليدوي.
5. `BackupManager` يصدّر/يستورد `darkTheme` فقط (بدون `themeMode` الثلاثي).
6. `SmsCutoff.central/cardSet` جاهزين لكن غير موصولين في شاشات الفيزا.
7. طلب إذن RECEIVE_SMS غير موصول بأي شاشة.
8. `MigrationManager` لا يهاجر بعض مفاتيح prefs (`req_ign`, `req_pin`, `req_meta`, `sched_seen/done`, `nearmiss`, `bal_alerts`).
9. حساب `CentralSalary.needMonth` غير منفذ حرفيًا.
10. لا تصنيف/إلحاق SMS في Room (القراءة on-demand، زي القديم).

### 6) إغلاق الفجوات المتبقية — جولة 18

| المحور | ما تم |
|---|---|
| حذف APIs | `AdminFeeDao.delete(cardId)` · `TransferFeeDao.deleteByBank(bankId)` · `SmsRuleDao.deleteByCard(cardId)` (+ repositories/impls) — و`HomeViewModel.purgeBank` بقى يحذف فعليًا |
| BankTile | Room entity `bank_tiles` + DAO + `BankTileRepository` + `BankTileRepositoryImpl` · Room v6 + `MIGRATION_5_6` + DI · ترحيل من prefs القديمة عند أول قراءة |
| بيانات البنك | كارت «بيانات البنك» في إعدادات الصفحة: تعديل الاسم + إضافة/حذف أرقام الحسابات |
| PageTheme/ThemeMode | `rememberStoredDarkTheme()` — PageTheme وFloosyTheme يتبعان `ThemeMode` (AUTO/LIGHT/DARK) |
| BackupManager | يصدّر/يستورد `themeMode` (مع رجوع لـ`darkTheme` للملفات القديمة) |
| MigrationManager | مرحلة `migrated_v2`: `ui_theme.night`, `req_ign`, `sched_seen/done`, `nearmiss`, `bal_alerts`, `rl_*`, `sms_rules`, `cnrl_*` + دعم الصيغ المفهرسة (req_tpl/sched/central_cards) |
| SmsCutoff | `VisaMonthViewModel` بيحسب `cutoff = SmsCutoff.card(periodStart, openingStart)` + `SmsCutoff.notice()` |
| إذن SMS | SettingsScreen يطلب `READ_SMS` ثم `RECEIVE_SMS` تلقائيًا + عرض حالة الإذنين |
| Navigation | `SmsRulesScreen.onNavigate` → `near_miss` (زر «رسايل محتاجة مراجعة» شغّال) |
| المركزي | `CentralEngine.needMonth(posts, now)` + `CentralViewModel.needMonthName` + أولوية needMonth في شاشة المركزي |
| منتقي الوقت | `TimePickerDialog` (24h) بعد منتقي اليوم في الحركة اليدوية وتاريخ بدء الاحتساب |
| Helper classes | تدقيق 23 كلاس: Symbols/SmartBack/RequestMatch/CentralMatch/BalanceFields/BalanceAmountRow/CardDeckMotion/GalleryDots/DataVersion/CardTextStore/InstallmentFormKit/UiPager/UiKit/UiToast/UiRipple/UiTouch — مغطّاة · ColorWheel أُضيف كـ`components/ColorWheel.kt` (غير موصول) |
| غير منفذ | انتقالات `UiAnim` (navigation-compose 2.5.1) · `BackupScopeFiles/Remap/Rescue/Prefs` · `OpeningStore.savedAt` |


### 7) إغلاق فجوات التدقيق — جولة 19

| المحور | ما تم |
|---|---|
| الترحيل المفهرس (حرج) | `LegacyIndexedParsers.kt` — قراءة الصيغة المفهرسة لكل المخازن القديمة (`bank_cards`, `mov_*`, `ins_*`/`ins_A_*`/`insp_*`, `cnsal_main`, `cnmn_*`, `trf_*`, `adm_*`, `op_*`/`central_range`/`po_*`, `opmode_*`, `opmonth_*`, `home_grid`, `bank_tiles`, `page_colors_v1`, `card_texts`, `central_one`, `req_min`, `cncy_*`) + 16 اختبار JVM |
| مرحلة الترحيل | `migrated_v3` في `MigrationManager` — تشغيل شامل idempotent للمخازن (قبل `LegacyCleanup`) + ضمان كارت `C_main` |
| حذف الكارت cascade | `BankCardViewModel`/`VisaCardViewModel`: حركات + قواعد + مصاريف إدارية/تحويل + افتتاحي + خطط الأقساط `A_<id>`/`<id>` + المنزّل + `visa_month_ops` + قالب مديونية + الصورة |
| الحد الأدنى للرصيد | `CentralEngine.currentBalance` + `RequestEngine.shouldShow` بالرصيد الحقيقي + كارت الريكوست يعرض الرصيد وتنبيه «تحت الحد الأدنى» |
| الشارة الموحدة | `BadgeViewModel.badge` = جديد الريكوست (30 يوم + seen) + المجدول + الحد الأدنى بالرصيد الحقيقي · `RequestViewModel.refreshBadge` بنفس الحساب |
| تنبيهات الأرصدة | `BankAhliEngine.scopedAlerts` + `ScopedBalanceAlertsCard` في الأهلي وقالب البنك |
| رصيد الديبت | شروط `isPrepaid || isDebit` للرصيد الشهري والسابق |
| الرئيسية | تبديل قائمة/شبكة (`cards_list` في `floosy_ui`) + صف قائمة كامل |
| ريكوست | `purgeOlderThan` (30 يوم) للتثبيت/التجاهل + إعادة قراءة pins |
| الأهلي | شارة رسائل جديدة بجوار العنوان قبل `markBankSeen` |
| بيانات البنك | كارت كامل: اسم/أيقونة (قص دائري)/صور حسابات/أرقام حسابات (بتأكيد المسح)/مسح بيانات/حذف بنك/إرجاع الافتراضي |
| إعدادات الريكوست | كارت «تنبيه الأرصدة» (قائمة + إضافة بنك/حساب/حد بإشارة) |
