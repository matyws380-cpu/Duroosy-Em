# سياسة الخصوصية — دروسي (Duroosy 5.0)

*آخر تحديث: 18 ديسمبر 2026*

## 1. البيانات المحلية
يخزّن تطبيق **دروسي** جميع بياناتك الدراسية محلياً على جهازك فقط (باستخدام Room وDataStore)، بما يشمل:
- المواد الدراسية، الدروس، الجدول الأسبوعي، جلسات التركيز، وبطاقات المراجعة.
- دفتر الأخطاء، الامتحانات التجريبية، مساعد الحفظ، ملاحظات «تدبر وفهم»، وملازم PDF التي تستوردها.
- تفضيلات المظهر، التنبيهات، وإعدادات التحديثات الذكية.

يمكنك تصدير نسخة احتياطية كاملة (ZIP مشمولة ببصمة SHA-256) أو حذف جميع البيانات نهائياً من داخل **الإعدادات → إدارة التخزين والبيانات**.

## 2. مجتمع دروسي وحساب Google (اختياري)
- لا يُطلب تسجيل الدخول لاستخدام أي ميزة مذاكرة محلية.
- عند فتح **مجتمع دروسي — رأيك يطوّرنا**، يتم تسجيل الدخول عبر **Google Sign-In (`CredentialManager`)** لحماية المشاركات ومنع الإساءة.
- **عدم كشف البيانات الشخصية**: تظهر فقط اسم العرض المختصر في التقييمات والآراء والاقتراحات، ولا يُنشر بريدك الإلكتروني علناً أبداً.
- **بلاغات الأعطال**: خاصة بالمرسل والإدارة المعتمدة فقط. عند إرفاق صورة من منتقي الصور (Photo Picker)، يُحفظ وصف/ملاحظة محلية فقط حالياً (دون رفع الصورة لخادم تخزين خارجي ما لم يتم تفعيل Firebase Storage مستقبلاً). بيانات الجهاز ونظام التشغيل تُرفق فقط بموافقتك الصريحة.

## 3. ميزات الذكاء الاصطناعي (اختيارية)
عند استخدام **دُرّي AI** أو حل المسائل بالصور أو تلخيص الملازم أو توليد الاختبارات:
- يُرسل نص سؤالك وسياق المحادثة القريب (أو الصورة/صفحة PDF التي اخترتها أنت فقط) عبر **Firebase AI Logic** المحمي بـ **App Check** إلى خدمة Gemini لمعالجة الطلب وإرجاع الإجابة.
- لا يجمع التطبيق أو يبيع أي بيانات شخصية لأغراض إعلانية.

## 4. الأذونات الاختيارية
- **`RECORD_AUDIO`**: يُطلب فقط عند الضغط على زر الميكروفون للتحدث مع دُرّي AI.
- **`POST_NOTIFICATIONS`**: يُطلب فقط عند تفعيل التذكيرات اليومية أو إشعارات التحديثات.
- **`REQUEST_INSTALL_PACKAGES`**: يُستخدم فقط إذا اخترت تثبيت تحديث رسمي عبر **GitHub Releases** بعد فحص بصمة SHA-256 ومطابقة اسم الحزمة وشهادة التوقيع.

## 5. حذف البيانات
يمكنك في أي وقت مسح كافة بياناتك المحلية فوراً من داخل الإعدادات، كما يمكنك تعديل أو حذف تقييمك وآرائك واقتراحاتك الجديدة من داخل **مجتمع دروسي**.

---

# Privacy Policy — Duroosy 5.0 (English Summary)

- **Local-First Storage**: Subjects, lessons, flashcards, error logs, memorization items, reflections, exams, and imported PDFs live locally on your device (Room & DataStore) with SHA-256 ZIP backup export and full local wipe controls.
- **Optional Community & Google Sign-In**: All study features work offline without signing in. **Community** uses Google Sign-In (`CredentialManager`) strictly to protect ratings, opinions, suggestions, and private bug reports (`DR-XXXXXX`). User emails are never exposed publicly. Bug report Photo Picker selection records a local note (`attachmentNote`) only; cloud image uploads are not active unless Firebase Storage is enabled later. Device info is opt-in.
- **Optional AI Processing**: Prompts and explicitly selected media for **Dorry AI** are routed through **Firebase AI Logic** protected by **App Check**.
- **Optional Permissions**: `RECORD_AUDIO` (voice dictation), `POST_NOTIFICATIONS` (reminders & update alerts), `REQUEST_INSTALL_PACKAGES` (official GitHub Releases APK update after SHA-256, package, version, and signing certificate verification).
- **No Ads or Data Selling**: Duroosy does not sell personal data or include advertising trackers.
