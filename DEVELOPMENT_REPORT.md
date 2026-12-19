# تقرير التطوير الهندسي — دُرُوسي 2026–2027

## 1. ملخص ما تم بناؤه وتحديثه داخل المشروع القائم
بدون حذف أي ميزة سابقة وبدون المساس بـ `applicationId` أو `namespace` أو `DuroosyDatabase` (Room v7) أو إعدادات التوقيع أو Firebase:

### طبقة المناهج والتقدّم (`app/src/main/java/com/example/curriculum/`)
1. **`CurriculumModels.kt`:** نماذج `@Immutable` كاملة للمسارات والمواد والوحدات والدروس والمصطلحات والأمثلة والفيديوهات وملفات PDF والأسئلة (`12` نوع سؤال، `9` حالات تحقق، `4` مستويات تطابق فيديو).
2. **`CurriculumRepository.kt`:** دمج حزم JSON الثلاث (`core_subjects.json`, `stem_subjects.json`, `business_arts_activities.json`) مع قابلية تحميل ملف CMS بعيد (`filesDir/curriculum/bac_2026_2027_remote.json`) وفلترة صارمة لمسار الطالب (`subjectsForSelectedTrack`).
3. **`CurriculumProgressStore.kt`:** تخزين JSON ذري معزول (`filesDir/curriculum/student_progress.json`) يحفظ المسار والتخصص وحالة كل درس وأفضل درجة اختبار والأسئلة الضعيفة ومواضع استئناف الفيديو — **صفر مخاطر Migration على Room v7**.
4. **`PdfLibraryManager.kt`:** محرّك تنزيل HTTPS داخلي مع دعم `Range` (إيقاف/استكمال)، منع التنزيل المكرر، فحص المساحة عبر `StatFs`، التحقق من ترويسة `%PDF-`، والاستبدال الآمن `.bak`.

### الشاشات الجديدة وترقية الشاشات القائمة
5. **`PdfLibraryScreen.kt`:** فلاتر بالمادة ونوع الملف، ملخص المساحة، بطاقات صادقة لتمييز PDF المباشر عن روابط البوابات، شريط تقدم/إيقاف/استكمال/حذف مؤكّد.
6. **`CurriculumBrowserScreen.kt`:** مبدّل «مساري المختار» مقابل «عرض كل المسارات»، شارة «مراجعة الأسئلة الضعيفة»، استكمال آخر درس، وتوسيع الوحدات والدروس.
7. **`LessonStudyScreen.kt`:** ترتيب القسم الثامن كاملاً (تقدّم الدرس → فيديو YouTube IFrame بملء الشاشة → شرح مكتوب ومربع تأكيد القراءة → أهداف ومتطلبات → مصطلحات → أمثلة محلولة → قواعد وأخطاء شائعة وملخص → ملفات PDF المرتبطة → اختبار تفاعلي مع تتبّع الأخطاء وإعادة التدريب → تنقل سابق/تالي/وحدة).
8. **ترقية `PdfReaderScreen.kt`:** إضافة **الوضع الليلي (`Night Mode`)** و**ملء الشاشة (`Fullscreen`)** وتحسين تباين الأيقونات والعناوين، وحماية حفظ الإشارات المرجعية عندما يكون `file.id <= 0`.
9. **ترقية `InAppVideoPlayerDialog.kt`:** دعم `startSeconds` لاستئناف التشغيل وتحسين التباين اللوني.

### التكامل والأمان
10. **التنقل (`AppOverlayRoute`, `DuroosyNavShell.kt`, `DuroosyNavDrawerAndBars.kt`, `HomeScreen.kt`):** إضافة مدخلَي **مناهج البكالوريا 2026–2027** و**مكتبة الكتب والملفات PDF** في القائمة الجانبية وفي أعلى شبكة الأدوات بالصفحة الرئيسية.
11. **`StudyRepository.savePdfBookmark`:** إضافة حارس `if (bookmark.fileId <= 0L) return` لتفادي تعطل Foreign Key عند فتح الكتب الرسمية المحمّلة.
12. **`firestore.rules`:** إضافة قواعد قراءة فقط لـ `/curriculum_manifest/{docId}` و`/curriculum_lessons/{lessonId}` مع حصر الكتابة بالمشرف (`isAdmin()`).

## 2. ما لم يتغير (ضمان السلامة)
- `applicationId = "com.aistudio.duroosy.kqmtxr"`
- `namespace = "com.example"`
- `DuroosyDatabase` عند الإصدار **7** بدون تعديل جداول أو هجرات
- `signingConfigs` و`buildTypes.*.signingConfig`
- إعدادات Google Sign-In عبر `CredentialManager`
- لا توجد أذونات تخزين عامة (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES`)
