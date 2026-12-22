# DUROOSY FULL AUDIT — التدقيق الشامل لتطبيق دُرُوسي

**التاريخ:** 2026-12-20
**الهوية الثابتة (محفوظة بالكامل):**
- `applicationId`: `com.aistudio.duroosy.kqmtxr`
- `namespace`: `com.example`
- **الإصدار الحالي في الكود (قبل الإصلاح):** `versionName = "5.0"`, `versionCode = 5`
- **الإصدار المنشور فعلياً على GitHub Releases (تم التحقق الحي):** `versionName = "5.0.1"`, `versionCode = 6` (`releaseDate: 2026-12-19`, `sha256: eb205ef6114d1b2ff2fcbac753bbb30662ecc69a769e46935c06bd5c350d3058`, `sizeBytes: 6612650`)
- **المستودع:** `https://github.com/matyws380-cpu/Duroosy-Em`
- **حجم الكود:** 92 ملف Kotlin في `app/src/main/java` + 7 ملفات اختبار في `app/src/test/java`.

---

## 1. تصنيف الميزات الفعلي (UI → ViewModel → Repository → Data → Result)

| الميزة | التصنيف | الدليل والأثر الفعلي |
|---|---|---|
| متصفح المنهج وشاشة دراسة الدرس (9 تبويبات RTL) | **2 — مطبقة وتحتاج توسعة فهرس باقي المواد** | 13 مادة، 35 وحدة، 82 درساً، `CurriculumRepository` يدمج 3 ملفات JSON + 13 ملف بنك أسئلة معياري. |
| مكتبة PDF المباشرة والقارئ الداخلي | **1 — مطبقة ومختبرة آلياً** / **6 — غير مختبرة على جهاز حقيقي** | 67 ملف PDF مباشراً (HTTP 200 `%PDF`)، فتح مباشر عند `pageStart` للدرس، إشارات مرجعية وملاحظات، التحقق من ترويسة `%PDF`. |
| نظام فيديوهات الدروس المدمجة | **1 — مطبقة ومختبرة آلياً** / **6 — غير مختبرة على جهاز حقيقي** | 164 فيديو YouTube فريداً (2 لكل درس) تم التحقق منها عبر YouTube oEmbed (HTTP 200)، إصلاح تبديل WebView عبر `key(youtubeId, retryKey)`. |
| بنك الأسئلة ومحرك الاختبارات | **2 — مطبقة وتحتاج توسعة أكثر** | 747 سؤالاً فريداً (`247` أساسياً + `500` في 13 بنكاً معيارياً)، تصحيح موضوعي + إظهار الإجابة النموذجية + وضع الأخطاء فقط. لا يوجد بعد تقييم مقالي دلالي بالذكاء الاصطناعي داخل `LessonQuizCard` نفسه (متاح في `MockExamScreen`). |
| دُرّي AI (الذكاء الاصطناعي التعليمي) | **2 — مطبقة ويمكن توسعة أوضاعها** | Firebase AI Logic (`Firebase.ai`) + App Check + ذاكرة متعددة الأدوار (`DorryAiContext.buildWindow`) + 8 أساليب شرح (نضيف وضعَي المقارنة ومن الصفر وتقييم الإجابة). |
| قاعدة البيانات المحلية (Room v7) | **1 — مطبقة ومستقرة** | 14 Entity و6 هجرات صريحة (`1→2..6→7`) بدون `fallbackToDestructiveMigration()`. |
| نظام التحديثات (GitHub Releases) | **4 — تعارض إصدار حرج في الكود** | `UpdateRepository` قوي (HTTPS + SHA-256 + مطابقة Package + شهادة التوقيع + Resume)، لكن `app/build.gradle.kts` يحمل `versionCode = 5` بينما المنشور الحي هو `versionCode = 6 (5.0.1)`! كما أن workflow لا يعيد رفع `latest.json` إلى فرع `main` بل إلى Release assets فقط. |
| المجتمع والتقييمات والأدمن (Firebase) | **1 — مطبقة ومؤمّنة** / **6 — غير مختبرة على جهاز حقيقي** | Google Sign-In عبر Credential Manager + `firestore.rules` (Zero-Trust, default-deny، حساب الأدمن الموثّق `matyws380@gmail.com`). |
| النسخ الاحتياطي والاستعادة v4 | **1 — مطبقة ومختبرة آلياً** | ZIP + SHA-256 + دعم التوافق العكسي مع JSON القديم. |
| المخطط ومؤقت التركيز والبطاقات التعليمية والإنجازات | **1 — مطبقة** / **6 — غير مختبرة على جهاز حقيقي** | Room + WorkManager + إشعارات `StudyReminderScheduler`. |
| تجربة الأجهزة اللوحية (Galaxy Tab A9+) | **2 — متجاوبة جزئياً** | تستخدم `BoxWithConstraints` و`widthIn(max = 920.dp/760.dp)` لكنها تحتاج اختباراً حقيقياً على Tab A9+ في الوضعين الطولي والعرضي. |

---

## 2. المشكلات الحقيقية المكتشفة والأولويات

### حرج (P0 — يجب الإصلاح الآن)
1. **تعارض رقم الإصدار (`versionCode = 5` مقابل المنشور الحي `6` / `5.0.1`)** في `app/build.gradle.kts`. يجب رفعه إلى `versionCode = 7`, `versionName = "5.2.0"` لمنع أي downgrade.
2. **فجوة تحديث `main/latest.json` في `.github/workflows/duroosy-release.yml`**: التطبيق يقرأ `raw.githubusercontent.com/.../main/latest.json` بينما الـ workflow يرفع `latest.json` كأصل في GitHub Release فقط ولا يحدّث فرع `main`!

### مرتفع (P1 — تحسين فوري آمن)
3. **اتساق الهوية البصرية (إزالة البنفسجي الشاذ)**: وُجد لون بنفسجي ثابت `Color(0xFF8B5CF6)` في `DuroosyNavDrawerAndBars.kt:268` — يُستبدل بـ `RoyalBlueBright` / `primary`.
4. **إمكانية الوصول (Touch Target)**: في `HomeScreen.kt:153` أيقونة صورة الطالب `StudentAvatarBadge` بحجم `38.dp` قابلة للضغط دون `minimumInteractiveComponentSize()`.
5. **توسعة أوضاع التدريس في دُرّي AI (`DorryAiContext.kt`)**: إضافة الأوضاع المطلوبة صراحة في القسم 9 (`CONCEPT_COMPARISON` مقارنة المفاهيم، `FROM_ZERO` علّمني من الصفر، `ANSWER_EVAL` تقييم إجابتي وتصحيح الأخطاء).
6. **توسعة اختبارات التحقق في `CurriculumSystemTest.kt`**: التحقق من أن `latest.json` و`versionCode` ومصادر الفيديو والأسئلة تلتزم بجميع القواعد.
7. **حماية الروابط غير الآمنة (`StudyRepository.kt:653`)**: قبول `http://` — يُفضّل ترقيته/توضيح تنبيه الأمان.

### متوسط (P2 — توصيات موثّقة لما بعد هذه الجلسة)
8. **`DuroosyDatabase.kt`**: `exportSchema = false` — يُوصى بتفعيل تصدير Schema مستقبلاً لاختبارات هجرة Room الآلية الكاملة.
9. **فهرسة كامل كتب المواد الـ 8 المتبقية** (الرياضيات، الكيمياء، المحاسبة، إدارة الأعمال، علم النفس، البرمجة، الثقافة المالية، اللغة الثانية) — حالياً تحتوي على دروس تأسيسية مكتملة لكنها لا تغطي فهرس الكتابين كاملاً.
10. **الوصول لملف Google Drive #18** (`1PcseGerzvj7B0IfMTrlcgagPH6P3emDL`) — يعيد `HTTP 401 Unauthorized` ويحتاج فتح المشاركة أو رفعه مباشرة.
11. **اختبار الأداء والبطارية والحركة على أجهزة حقيقية** (بما فيها Samsung Galaxy Tab A9+) — غير متاح داخل بيئة البناء السحابية.

---

## 3. الأمان والخصوصية
- **ممتاز:** `firestore.rules` يطبق Zero-Trust، Default Deny، وحماية كاملة لبيانات المستخدمين (`bug_reports`, `user_notifications`).
- **ممتاز:** لا توجد مفاتيح API مكتوبة صلبة في الكود، ويتم استخدام Firebase AI Logic + App Check.
- **ممتاز:** `UpdateRepository` يتحقق من HTTPS + GitHub domain + SHA-256 + packageName + versionCode + مطابقة شهادة التوقيع قبل فتح المثبّت.
- **ملاحظة:** لا يتم تعديل أي ملفات توقيع أو `debug.keystore*` أو `applicationId`.
